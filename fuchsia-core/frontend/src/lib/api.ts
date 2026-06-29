// Adapter over Flink's own REST API (gated by Fuchsia's authorization handler at the same origin)
// plus the tiny /fuchsia identity surface. All Flink-shape coupling lives here; components consume
// our stable types. The acting persona is sent as X-Fuchsia-User so the server enforces RBAC.
import { activeProvider } from "./auth-registry.svelte";
import type {
  CheckpointsInfo,
  ClusterInfo,
  ClusterOverview,
  ConfigEntry,
  ExceptionsInfo,
  Identity,
  JobDetail,
  JobSummary,
  TaskManager,
  Vertex,
} from "./types";

function headers(user?: string): Record<string, string> {
  // Credentials come from the active auth provider, so custom auth (SSO / cookie token / …) flows to
  // both Fuchsia's endpoints and the forwarded Flink REST API. Default sends the demo persona header.
  return { Accept: "application/json", ...activeProvider().authHeaders(user) };
}
async function get<T>(path: string, user?: string): Promise<T> {
  const res = await fetch(path, { headers: headers(user) });
  if (!res.ok) throw new Error(`${path} -> ${res.status}`);
  return res.json() as Promise<T>;
}

// Flink returns "NaN" (a string) for metrics that aren't available yet; `|| 0` doesn't catch it
// (truthy string), so coerce and guard explicitly — otherwise busy/backpressure render as "NaN%".
function num(x: unknown): number {
  const n = Number(x);
  return Number.isFinite(n) ? n : 0;
}

function mapState(s: string): string {
  return ({ CANCELLING: "CANCELED", FAILING: "FAILED", RECONCILING: "RESTARTING", INITIALIZING: "CREATED" } as Record<string, string>)[s] ?? s;
}

// Flink is inconsistent about subtask-count key casing: /jobs/overview emits lowercase ({running: 66}),
// /jobs/:id vertices emit UPPERCASE ({RUNNING: 2}). Normalize to UPPERCASE so TaskBadge matches the
// status palette (status.ts keys) everywhere.
function upperTasks(tasks: Record<string, any> | undefined): Record<string, number> {
  const out: Record<string, number> = {};
  for (const [k, v] of Object.entries(tasks ?? {})) out[k.toUpperCase()] = Number(v) || 0;
  return out;
}

let clusterName = "Apache Flink";
let clusterNameLoaded = false;
async function ensureClusterName(user?: string) {
  if (clusterNameLoaded) return;
  clusterNameLoaded = true;
  try {
    const cfg = await get<ConfigEntry[]>("/jobmanager/config", user);
    const addr = cfg.find((c) => c.key === "jobmanager.rpc.address")?.value;
    if (addr) clusterName = addr;
  } catch {
    clusterNameLoaded = false; // allow a retry on the next poll
  }
}

export const api = {
  // The authenticated identity (from cookie/token via the authorizer). Always available.
  async me(): Promise<Identity> {
    return get("/fuchsia/me");
  },
  // Runtime host/leader identity, resolved by the Fuchsia server inside the leading JobManager.
  async cluster(id: Identity): Promise<ClusterInfo> {
    return get("/fuchsia/cluster", id.user);
  },
  // Active backend authorizer + loaded server plugins (+ their UI module URLs) for the Plugins page.
  async plugins(id: Identity): Promise<{ authorizer: string; plugins: import("./types").PluginInfo[]; modules: string[] }> {
    return get("/fuchsia/plugins", id.user);
  },

  async overview(id: Identity): Promise<ClusterOverview> {
    const [o] = await Promise.all([get<any>("/overview", id.user), ensureClusterName(id.user)]);
    return {
      clusterName,
      flinkVersion: o["flink-version"],
      taskManagers: o.taskmanagers,
      slotsTotal: o["slots-total"],
      slotsAvailable: o["slots-available"],
      jobsRunning: o["jobs-running"],
      jobsFinished: o["jobs-finished"],
      jobsFailed: o["jobs-failed"],
      jobsCanceled: o["jobs-cancelled"],
    };
  },

  async jobs(id: Identity): Promise<JobSummary[]> {
    const d = await get<any>("/jobs/overview", id.user);
    return (d.jobs ?? [])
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
      .sort((a: JobSummary, b: JobSummary) => a.name.localeCompare(b.name) || a.id.localeCompare(b.id));
  },

  async vertexSubtasks(id: Identity, jobId: string, vertexId: string): Promise<import("./types").SubtaskInfo[]> {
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
  },

  async job(id: Identity, jobId: string): Promise<JobDetail | null> {
    let d: any;
    try {
      d = await get<any>(`/jobs/${jobId}`, id.user);
    } catch (e) {
      const m = String(e);
      if (m.includes("404") || m.includes("403")) return null;
      throw e;
    }

    // edges from the plan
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
      d.vertices.map((v: any) =>
        get<any[]>(`/jobs/${jobId}/vertices/${v.id}/subtasks/metrics?get=${metricNames}`, id.user).catch(() => []),
      ),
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
  },

  async taskManagers(id: Identity): Promise<TaskManager[]> {
    const d = await get<any>("/taskmanagers", id.user);
    return await Promise.all(
      (d.taskmanagers ?? []).map(async (tm: any): Promise<TaskManager> => {
        const heapMaxMb = Math.round(((tm.memoryConfiguration?.taskHeap ?? 0) + (tm.memoryConfiguration?.frameworkHeap ?? 0)) / (1024 * 1024));
        let heapUsedMb = 0;
        try {
          const hm = await get<any[]>(`/taskmanagers/${tm.id}/metrics?get=Status.JVM.Memory.Heap.Used`, id.user);
          heapUsedMb = Math.round((parseFloat(hm[0]?.value) || 0) / (1024 * 1024));
        } catch {
          /* leave 0 */
        }
        return {
          id: tm.id,
          host: String(tm.id).split(":")[0],
          slotsTotal: tm.slotsNumber,
          slotsFree: tm.freeSlots,
          cpuCores: Math.round(tm.hardware?.cpuCores ?? 0),
          heapUsedMb,
          heapMaxMb,
          status: "RUNNING",
        };
      }),
    );
  },

  async jmConfig(id: Identity): Promise<ConfigEntry[]> {
    const c = await get<ConfigEntry[]>("/jobmanager/config", id.user);
    return [...c].sort((a, b) => a.key.localeCompare(b.key));
  },

  async logSources(id: Identity): Promise<{ key: string; label: string; base: string }[]> {
    const tms = await get<any>("/taskmanagers", id.user).catch(() => ({ taskmanagers: [] }));
    return [
      { key: "jm", label: "Job Manager", base: "/jobmanager" },
      ...(tms.taskmanagers ?? []).map((t: any) => ({
        key: t.id,
        label: `TaskManager · ${String(t.id).split(":")[0]}`,
        base: `/taskmanagers/${t.id}`,
      })),
    ];
  },
  async logFiles(id: Identity, base: string): Promise<{ name: string; size: number }[]> {
    const d = await get<any>(`${base}/logs`, id.user);
    return d.logs ?? [];
  },
  async logContent(id: Identity, base: string, name: string): Promise<string> {
    const res = await fetch(`${base}/logs/${name}`, { headers: { "X-Fuchsia-User": id.user } });
    if (res.status === 403) throw new Error("403");
    if (!res.ok) throw new Error(String(res.status));
    return res.text();
  },

  async jobExceptions(id: Identity, jobId: string): Promise<ExceptionsInfo> {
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
  },

  async jobCheckpoints(id: Identity, jobId: string): Promise<CheckpointsInfo> {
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
  },

  async jobConfig(id: Identity, jobId: string): Promise<ConfigEntry[]> {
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
  },

  // Operator watermark (the slowest subtask's current watermark); null if event time isn't tracked.
  async vertexWatermark(id: Identity, jobId: string, vertexId: string): Promise<number | null> {
    try {
      const d = await get<any[]>(`/jobs/${jobId}/vertices/${vertexId}/watermarks`, id.user);
      const vals = d.map((e) => parseInt(e.value, 10)).filter((n) => Number.isFinite(n) && n > -9223372036854775000);
      return vals.length ? Math.min(...vals) : null;
    } catch {
      return null;
    }
  },

  async action(
    id: Identity,
    jobId: string,
    action: string,
    params: Record<string, string> = {},
  ): Promise<{ ok: boolean; denied: boolean; message: string }> {
    let path = "";
    let method = "POST";
    let body: string | undefined;
    if (action === "cancel") {
      path = `/jobs/${jobId}?mode=cancel`;
      method = "PATCH";
    } else if (action === "stop") {
      path = `/jobs/${jobId}/stop`;
      body = JSON.stringify({ drain: false });
    } else if (action === "savepoint") {
      path = `/jobs/${jobId}/savepoints`;
      body = JSON.stringify({ "cancel-job": false });
    } else if (action === "rescale") {
      path = `/jobs/${jobId}/rescale?parallelism=${params.parallelism ?? ""}`;
      method = "PATCH";
    } else {
      return { ok: false, denied: false, message: "unknown action" };
    }
    const res = await fetch(path, { method, headers: { ...headers(id.user), "Content-Type": "application/json" }, body });
    if (res.status === 403) {
      const j = await res.json().catch(() => ({}));
      return { ok: false, denied: true, message: j.error || "Not permitted" };
    }
    if (res.ok) {
      const label = action.charAt(0).toUpperCase() + action.slice(1);
      return { ok: true, denied: false, message: `${label} requested` };
    }
    const txt = await res.text().catch(() => "");
    return { ok: false, denied: false, message: `${action} failed (${res.status})${txt ? ": " + txt.slice(0, 140) : ""}` };
  },
};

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
