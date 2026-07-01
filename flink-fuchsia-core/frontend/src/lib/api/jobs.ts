// Job-scoped reads: the job list, a job's dataflow + live metrics, and the per-tab detail (subtasks,
// checkpoints, exceptions, config, watermarks). All Flink-shape mapping into our stable types lives here.
import { get } from "./http";
import { num, mapState, upperTasks } from "./normalize";
import type {
  CheckpointConfig,
  CheckpointDetail,
  CheckpointsInfo,
  ConfigEntry,
  ExceptionsInfo,
  Identity,
  JobDetail,
  JobSummary,
  SubtaskInfo,
  Vertex,
} from "../types";

export async function jobs(id: Identity): Promise<JobSummary[]> {
  const d = await get<any>("/jobs/overview", id.user);
  return (
    (d.jobs ?? [])
      .map((j: any): JobSummary => ({
        id: j.jid,
        name: j.name,
        owner: "",
        status: mapState(j.state),
        startTime: j["start-time"],
        durationMs: j.duration,
        parallelism: j.tasks?.total ?? 0,
        recordsPerSec: 0, // per-job rate would need per-vertex metric calls; shown live in the detail view
        tasks: upperTasks(j.tasks),
      }))
      // Flink returns jobs in an unstable order; sort deterministically so the list doesn't reshuffle.
      .sort((a: JobSummary, b: JobSummary) => a.name.localeCompare(b.name) || a.id.localeCompare(b.id))
  );
}

export async function vertexSubtasks(id: Identity, jobId: string, vertexId: string): Promise<SubtaskInfo[]> {
  const d = await get<any>(`/jobs/${jobId}/vertices/${vertexId}`, id.user);
  return (d.subtasks ?? []).map((s: any) => ({
    index: s.subtask ?? 0,
    status: mapState(s.status ?? "RUNNING"),
    host: s.host ?? s["taskmanager-id"] ?? "—",
    recordsIn: s.metrics?.["read-records"] ?? 0,
    recordsOut: s.metrics?.["write-records"] ?? 0,
    bytesIn: s.metrics?.["read-bytes"] ?? 0,
    bytesOut: s.metrics?.["write-bytes"] ?? 0,
    durationMs: s.duration ?? 0,
  }));
}

export async function job(id: Identity, jobId: string): Promise<JobDetail | null> {
  let d: any;
  try {
    d = await get<any>(`/jobs/${jobId}`, id.user);
  } catch (e) {
    const m = String(e);
    if (m.includes("404") || m.includes("403")) return null;
    throw e;
  }

  const idx = new Map<string, number>(d.vertices.map((v: any, i: number) => [v.id, i]));
  const downstream: number[][] = d.vertices.map(() => []);
  for (const node of d.plan?.nodes ?? []) {
    const to = idx.get(node.id);
    if (to == null) continue;
    for (const inp of node.inputs ?? []) {
      const from = idx.get(inp.id);
      if (from != null) downstream[from].push(to);
    }
  }

  // live per-vertex rates / busy / backpressure — aggregated across subtasks by Flink
  // (sum for throughput, avg for the 0..1000ms/s ratios).
  const metricNames = "numRecordsInPerSecond,numRecordsOutPerSecond,busyTimeMsPerSecond,backPressuredTimeMsPerSecond";
  const metrics = await Promise.all(
    d.vertices.map((v: any) => get<any[]>(`/jobs/${jobId}/vertices/${v.id}/subtasks/metrics?get=${metricNames}`, id.user).catch(() => [])),
  );

  const vertices: Vertex[] = d.vertices.map((v: any, i: number): Vertex => {
    const m: Record<string, any> = {};
    for (const e of metrics[i]) m[e.id] = e;
    return {
      id: v.id,
      name: v.name,
      parallelism: v.parallelism,
      status: mapState(v.status),
      tasks: upperTasks(v.tasks),
      recordsInPerSec: Math.round(num(m.numRecordsInPerSecond?.sum)),
      recordsOutPerSec: Math.round(num(m.numRecordsOutPerSecond?.sum)),
      busy: Math.min(1, num(m.busyTimeMsPerSecond?.avg) / 1000),
      backpressure: Math.min(1, num(m.backPressuredTimeMsPerSecond?.avg) / 1000),
      downstream: downstream[i].sort((a, b) => a - b),
    };
  });

  const checkpoint = await loadCheckpoint(jobId, id.user);
  const recordsPerSec = Math.max(0, ...vertices.map((v) => v.recordsOutPerSec));

  return {
    id: d.jid,
    name: d.name,
    owner: "",
    status: mapState(d.state),
    startTime: d["start-time"] ?? 0,
    durationMs: d.duration ?? 0,
    parallelism: Math.max(0, ...vertices.map((v) => v.parallelism)),
    recordsPerSec,
    vertices,
    checkpoint,
  };
}

export async function jobExceptions(id: Identity, jobId: string): Promise<ExceptionsInfo> {
  const d = await get<any>(`/jobs/${jobId}/exceptions`, id.user);
  const entries = d.exceptionHistory?.entries ?? [];
  return {
    rootException: d["root-exception"] ?? null,
    rootTimestamp: d.timestamp ?? null,
    truncated: d.exceptionHistory?.truncated ?? false,
    history: entries.map((e: any) => ({
      name: e.exceptionName ?? "Exception",
      stacktrace: e.stacktrace ?? "",
      timestamp: e.timestamp ?? null,
      taskName: e.taskName ?? null,
      location: e.location ?? e.taskManagerId ?? null,
    })),
  };
}

export async function jobCheckpoints(id: Identity, jobId: string): Promise<CheckpointsInfo> {
  const d = await get<any>(`/jobs/${jobId}/checkpoints`, id.user);
  const c = d.counts ?? {};
  return {
    counts: {
      completed: c.completed ?? 0,
      failed: c.failed ?? 0,
      inProgress: c.in_progress ?? 0,
      restored: c.restored ?? 0,
      total: c.total ?? 0,
    },
    history: (d.history ?? []).map((h: any) => ({
      id: h.id ?? 0,
      status: h.status ?? "",
      isSavepoint: h.is_savepoint ?? false,
      triggerTimestamp: h.trigger_timestamp ?? 0,
      ackTimestamp: h.latest_ack_timestamp ?? 0,
      durationMs: h.end_to_end_duration ?? 0,
      stateSize: h.state_size ?? h.checkpointed_size ?? 0,
    })),
  };
}

/** A job's checkpointing configuration (static — fetch once). */
export async function jobCheckpointConfig(id: Identity, jobId: string): Promise<CheckpointConfig> {
  const d = await get<any>(`/jobs/${jobId}/checkpoints/config`, id.user);
  return {
    mode: d.mode ?? "",
    timeoutMs: d.timeout ?? 0,
    minPauseMs: d.min_pause ?? 0,
    maxConcurrent: d.max_concurrent ?? 0,
    unaligned: d.unaligned_checkpoints ?? false,
    externalized: d.externalization?.enabled ?? false,
    deleteOnCancel: d.externalization?.delete_on_cancellation ?? false,
    tolerableFailed: d.tolerable_failed_checkpoints ?? 0,
    stateBackend: d.state_backend ?? "",
    storage: d.checkpoint_storage ?? "",
  };
}

/** One checkpoint's per-operator breakdown. Tasks are keyed by vertex id; the UI resolves names. */
export async function jobCheckpointDetail(id: Identity, jobId: string, checkpointId: number): Promise<CheckpointDetail> {
  const d = await get<any>(`/jobs/${jobId}/checkpoints/details/${checkpointId}`, id.user);
  const tasks = Object.entries((d.tasks ?? {}) as Record<string, any>).map(([vertexId, t]) => ({
    vertexId,
    ackSubtasks: t.num_acknowledged_subtasks ?? 0,
    numSubtasks: t.num_subtasks ?? 0,
    stateSize: t.state_size ?? 0,
    checkpointedSize: t.checkpointed_size ?? 0,
    durationMs: t.end_to_end_duration ?? 0,
    alignmentBuffered: t.alignment_buffered ?? 0,
  }));
  return {
    id: d.id,
    status: d.status ?? "",
    isSavepoint: d.is_savepoint ?? false,
    checkpointType: d.checkpoint_type ?? "",
    durationMs: d.end_to_end_duration ?? 0,
    stateSize: d.state_size ?? 0,
    checkpointedSize: d.checkpointed_size ?? 0,
    alignmentBuffered: d.alignment_buffered ?? 0,
    ackSubtasks: d.num_acknowledged_subtasks ?? 0,
    numSubtasks: d.num_subtasks ?? 0,
    externalPath: d.external_path || null,
    tasks,
  };
}

export async function jobConfig(id: Identity, jobId: string): Promise<ConfigEntry[]> {
  const d = await get<any>(`/jobs/${jobId}/config`, id.user);
  const ec = d["execution-config"] ?? {};
  const base: ConfigEntry[] = [
    { key: "Execution mode", value: String(ec["execution-mode"] ?? "—") },
    { key: "Restart strategy", value: String(ec["restart-strategy"] ?? "—") },
    { key: "Parallelism", value: String(ec["job-parallelism"] ?? "—") },
    { key: "Object reuse", value: String(ec["object-reuse-mode"] ?? false) },
  ];
  const user = Object.entries(ec["user-config"] ?? {}).map(([k, v]) => ({ key: k, value: String(v) }));
  return [...base, ...user];
}

/** Operator watermark (the slowest subtask's current watermark); null if event time isn't tracked. */
export async function vertexWatermark(id: Identity, jobId: string, vertexId: string): Promise<number | null> {
  try {
    const d = await get<any[]>(`/jobs/${jobId}/vertices/${vertexId}/watermarks`, id.user);
    const vals = d.map((e) => parseInt(e.value, 10)).filter((n) => Number.isFinite(n) && n > -9223372036854775000);
    return vals.length ? Math.min(...vals) : null;
  } catch {
    return null;
  }
}

const cpIntervalCache: Record<string, number> = {};

async function loadCheckpoint(jobId: string, user: string) {
  const empty = { lastCompletedMs: null as number | null, intervalMs: 0, inProgress: false, sizeBytes: 0 };
  try {
    // Checkpoint interval is static for a job — fetch once and cache.
    let intervalMs = cpIntervalCache[jobId];
    if (intervalMs === undefined) {
      const cfg = await get<any>(`/jobs/${jobId}/checkpoints/config`, user).catch(() => ({}));
      const raw = cfg.interval ?? 0;
      intervalMs = !raw || raw >= 9_000_000_000_000_000 ? 0 : raw;
      cpIntervalCache[jobId] = intervalMs;
    }
    const cp = await get<any>(`/jobs/${jobId}/checkpoints`, user).catch(() => ({}));
    const latest = cp.latest?.completed;
    return {
      lastCompletedMs: latest?.latest_ack_timestamp ?? null,
      intervalMs,
      inProgress: (cp.counts?.in_progress ?? 0) > 0,
      sizeBytes: latest?.state_size ?? 0,
    };
  } catch {
    return empty;
  }
}
