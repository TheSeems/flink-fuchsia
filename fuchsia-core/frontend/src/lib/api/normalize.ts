// Small normalizers for Flink's quirky REST shapes, shared across the adapter modules.
import type { JobStatus } from "../types";

/** Flink returns "NaN" (a string) for not-yet-available metrics; coerce + guard so it renders as 0. */
export function num(x: unknown): number {
  const n = Number(x);
  return Number.isFinite(n) ? n : 0;
}

const STATE_ALIASES: Record<string, JobStatus> = {
  CANCELLING: "CANCELED",
  FAILING: "FAILED",
  RECONCILING: "RESTARTING",
  INITIALIZING: "CREATED",
};

/** Collapse Flink's transient states onto our stable status set. Unknown states pass through as-is
 *  (StatusPill/statusColor tolerate them), so the cast here is the single normalization point. */
export function mapState(s: string): JobStatus {
  return STATE_ALIASES[s] ?? (s as JobStatus);
}

// Flink is inconsistent about subtask-count key casing: /jobs/overview emits lowercase ({running: 66}),
// /jobs/:id vertices emit UPPERCASE ({RUNNING: 2}). Normalize to UPPERCASE so TaskBadge matches the
// status palette (status.ts keys) everywhere.
export function upperTasks(tasks: Record<string, any> | undefined): Record<string, number> {
  const out: Record<string, number> = {};
  for (const [k, v] of Object.entries(tasks ?? {})) out[k.toUpperCase()] = Number(v) || 0;
  return out;
}
