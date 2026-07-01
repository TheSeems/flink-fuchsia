// Normalizers for Flink's quirky REST shapes.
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

/** Collapse Flink's transient states onto our stable set; unknown states pass through (the cast is the
 *  single normalization point — StatusPill/statusColor tolerate them). */
export function mapState(s: string): JobStatus {
  return STATE_ALIASES[s] ?? (s as JobStatus);
}

// Flink casing trap: /jobs/overview subtask counts are lowercase ({running: 66}) but /jobs/:id vertices
// are UPPERCASE ({RUNNING: 2}). Force UPPERCASE so TaskBadge matches the status.ts palette keys.
export function upperTasks(tasks: Record<string, any> | undefined): Record<string, number> {
  const out: Record<string, number> = {};
  for (const [k, v] of Object.entries(tasks ?? {})) out[k.toUpperCase()] = Number(v) || 0;
  return out;
}
