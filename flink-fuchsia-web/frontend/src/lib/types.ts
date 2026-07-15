// Domain model for the UI, decoupled from Flink's REST shapes; `api.ts` maps responses onto these so
// components never touch the wire format.

export type JobStatus = "RUNNING" | "FINISHED" | "FAILED" | "CANCELED" | "RESTARTING" | "SUSPENDED" | "CREATED";

/** A single action the current user may or may not be allowed to perform (matches the backend SPI). */
export type Permission = "view" | "logs" | "cancel" | "stop" | "savepoint" | "rescale" | "submit" | "admin";

/** Who the request is acting as, and what they're allowed to do (permissions are cluster-global). */
export interface Identity {
  user: string;
  displayName: string;
  roles: string[];
  permissions: Permission[];
}

/** An uploaded program jar, from Flink's /jars listing. */
export interface UploadedJar {
  id: string;
  name: string;
  uploaded: number;
  /** Sole manifest entry class, when the jar declares exactly one. */
  entryClass: string | null;
}

export interface ClusterOverview {
  clusterName: string;
  flinkVersion: string;
  taskManagers: number;
  slotsTotal: number;
  slotsAvailable: number;
  jobsRunning: number;
  jobsFinished: number;
  jobsFailed: number;
  jobsCanceled: number;
}

/** A loaded server plugin, from the /fuchsia/plugins manifest. */
export interface PluginInfo {
  id: string;
  name: string;
  ui: boolean;
}

/** Runtime cluster identity, resolved server-side inside the leading JobManager JVM. */
export interface ClusterInfo {
  host: string;
  hostname: string;
  rpcEndpoint: string;
  restEndpoint: string;
  leaderAddress: string;
  isLeader: boolean;
  haMode: string;
}

export interface Vertex {
  id: string;
  name: string;
  parallelism: number;
  status: JobStatus;
  /** Per-status subtask counts (Flink's raw statuses, e.g. {RUNNING: 5, FINISHED: 1}). */
  tasks: Record<string, number>;
  /** 0..1 — drives the backpressure heat color in the DAG. */
  backpressure: number;
  /** 0..1 — how busy the operator is. */
  busy: number;
  recordsInPerSec: number;
  recordsOutPerSec: number;
  /** indices into the job's vertex list that this one feeds into. */
  downstream: number[];
}

export interface JobSummary {
  id: string;
  name: string;
  owner: string;
  status: JobStatus;
  startTime: number;
  durationMs: number;
  parallelism: number;
  recordsPerSec: number;
  /** Per-status subtask counts for this job (Flink's raw statuses, e.g. {RUNNING: 6}). */
  tasks: Record<string, number>;
}

export interface JobException {
  name: string;
  stacktrace: string;
  timestamp: number | null;
  taskName: string | null;
  location: string | null;
}
export interface ExceptionsInfo {
  rootException: string | null;
  rootTimestamp: number | null;
  history: JobException[];
  truncated: boolean;
}

export interface CheckpointStat {
  id: number;
  status: string;
  isSavepoint: boolean;
  triggerTimestamp: number;
  ackTimestamp: number;
  durationMs: number;
  stateSize: number;
}
export interface CheckpointsInfo {
  counts: { completed: number; failed: number; inProgress: number; restored: number; total: number };
  history: CheckpointStat[];
}

/** Per-operator stats within one checkpoint (from /checkpoints/details/:id). */
export interface CheckpointTaskStat {
  vertexId: string;
  ackSubtasks: number;
  numSubtasks: number;
  stateSize: number;
  checkpointedSize: number;
  durationMs: number;
  alignmentBuffered: number;
}

/** A job's checkpointing configuration (static for the job's lifetime). */
export interface CheckpointConfig {
  mode: string;
  timeoutMs: number;
  minPauseMs: number;
  maxConcurrent: number;
  unaligned: boolean;
  externalized: boolean;
  deleteOnCancel: boolean;
  tolerableFailed: number;
  stateBackend: string;
  storage: string;
}

/** One checkpoint's full breakdown: cluster-level totals + the per-operator rows. */
export interface CheckpointDetail {
  id: number;
  status: string;
  isSavepoint: boolean;
  checkpointType: string;
  durationMs: number;
  stateSize: number;
  checkpointedSize: number;
  alignmentBuffered: number;
  ackSubtasks: number;
  numSubtasks: number;
  externalPath: string | null;
  tasks: CheckpointTaskStat[];
}

export interface SubtaskInfo {
  index: number;
  status: JobStatus;
  host: string;
  recordsIn: number;
  recordsOut: number;
  bytesIn: number;
  bytesOut: number;
  durationMs: number;
}

export interface TaskManager {
  id: string;
  host: string;
  slotsTotal: number;
  slotsFree: number;
  cpuCores: number;
  heapUsedMb: number;
  heapMaxMb: number;
  status: "RUNNING" | "UNREACHABLE";
}

export interface ConfigEntry {
  key: string;
  value: string;
}

// Everything JobSummary has except the per-job `tasks` rollup — detail tracks status per vertex instead.
export type JobDetail = Omit<JobSummary, "tasks"> & {
  vertices: Vertex[];
  checkpoint: {
    lastCompletedMs: number | null;
    intervalMs: number;
    inProgress: boolean;
    sizeBytes: number;
  };
};
