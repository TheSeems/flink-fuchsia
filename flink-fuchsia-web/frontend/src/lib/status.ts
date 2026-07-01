// Job/subtask status colors, copied verbatim from Flink's web dashboard (config.service.ts COLOR_MAP)
// so Fuchsia matches upstream. Keyed by raw Flink status.
export const STATUS_COLORS: Record<string, string> = {
  RUNNING: "#52c41a",
  FAILED: "#f5222d",
  FINISHED: "#1890ff",
  CANCELED: "#fa8c16",
  CANCELING: "#faad14",
  CREATED: "#2f54eb",
  DEPLOYING: "#13c2c2",
  RECONCILING: "#eb2f96",
  SCHEDULED: "#722ed1",
  RESTARTING: "#13c2c2",
  INITIALIZING: "#738df8",
  // Flink has no SUSPENDED badge color; amber keeps it visible.
  SUSPENDED: "#faad14",
};

/** Order Flink renders the per-vertex task partition in (COLOR_MAP key order). */
export const TASK_STATUS_ORDER = [
  "CREATED",
  "SCHEDULED",
  "DEPLOYING",
  "RUNNING",
  "FINISHED",
  "CANCELING",
  "CANCELED",
  "FAILED",
  "RECONCILING",
  "INITIALIZING",
];

export function statusColor(status: string): string {
  return STATUS_COLORS[status] ?? "#8c8c8c";
}
