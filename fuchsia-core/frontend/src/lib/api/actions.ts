// Mutating job actions (cancel / stop / savepoint / rescale) and the rescale-capability probe.
import { get, headers } from "./http";
import type { Identity } from "../types";

// Outcome of a mutating action: ok, or denied (403 → RBAC), or failed (with the server's reason).
export type ActionResult = { ok: boolean; denied: boolean; message: string };

/** Turn a Flink response into an ActionResult. `verb` names the action for ok/error messages. */
async function actionResult(verb: string, res: Response): Promise<ActionResult> {
  if (res.status === 403) {
    const body = await res.json().catch(() => ({}) as { error?: string });
    return { ok: false, denied: true, message: body.error || "Not permitted" };
  }
  if (res.ok) {
    return { ok: true, denied: false, message: `${verb[0].toUpperCase()}${verb.slice(1)} requested` };
  }
  const detail = await res.text().catch(() => "");
  return { ok: false, denied: false, message: `${verb} failed (${res.status})${detail ? ": " + detail.slice(0, 140) : ""}` };
}

/** Send one mutating request (JSON body optional) and map the response. */
async function sendAction(user: string | undefined, verb: string, method: string, path: string, body?: unknown): Promise<ActionResult> {
  const res = await fetch(path, {
    method,
    headers: { ...headers(user), "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  return actionResult(verb, res);
}

type ResourceRequirements = Record<string, { parallelism: { lowerBound: number; upperBound: number } }>;

/**
 * Live rescale via the adaptive scheduler's resource-requirements endpoint (FLIP-291): read the current
 * per-vertex parallelism map, pin the target(s) to `parallelism`, and PUT it back. A JSON body (no query
 * string) so proxies can't mangle it; the classic ?parallelism= rescaling endpoint is gone. With a
 * `vertexId` only that operator is rescaled, otherwise the whole job.
 */
async function rescaleJob(user: string | undefined, jobId: string, parallelism: number, vertexId?: string): Promise<ActionResult> {
  const endpoint = `/jobs/${jobId}/resource-requirements`;
  const current = await fetch(endpoint, { headers: headers(user) });
  if (current.status === 403) {
    const body = await current.json().catch(() => ({}) as { error?: string });
    return { ok: false, denied: true, message: body.error || "Not permitted" };
  }
  if (!current.ok) {
    const detail = await current.text().catch(() => "");
    return { ok: false, denied: false, message: `Rescale unavailable (${current.status}) — live rescale needs the adaptive scheduler.${detail ? "\n\n" + detail : ""}` };
  }
  const reqs = (await current.json()) as ResourceRequirements;
  const vertices = vertexId ? [vertexId] : Object.keys(reqs);
  for (const v of vertices) reqs[v] = { parallelism: { lowerBound: parallelism, upperBound: parallelism } };
  return sendAction(user, "rescale", "PUT", endpoint, reqs);
}

export async function action(id: Identity, jobId: string, action: string, params: Record<string, string> = {}): Promise<ActionResult> {
  const user = id.user;
  switch (action) {
    case "cancel":
      return sendAction(user, "cancel", "PATCH", `/jobs/${jobId}?mode=cancel`);
    case "stop":
      return sendAction(user, "stop", "POST", `/jobs/${jobId}/stop`, { drain: false });
    case "savepoint":
      return sendAction(user, "savepoint", "POST", `/jobs/${jobId}/savepoints`, { "cancel-job": false });
    case "rescale":
      return rescaleJob(user, jobId, Math.trunc(Number(params.parallelism)), params.vertexId);
    default:
      return { ok: false, denied: false, message: "unknown action" };
  }
}

/**
 * Whether this job can be rescaled at runtime: true only on the adaptive scheduler, which is exactly
 * when the resource-requirements endpoint answers (the default scheduler 500s / older Flink 404s).
 */
export async function jobRescalable(id: Identity, jobId: string): Promise<boolean> {
  try {
    const res = await fetch(`/jobs/${jobId}/resource-requirements`, { headers: headers(id.user) });
    return res.ok;
  } catch {
    return false;
  }
}
