// Jar upload / run / delete — Flink's /jars API (gated like everything else). Failures surface
// Flink's { errors: [...] } payload as the Error message, tagged with status for RBAC hints.
import { headers } from "./http";
import type { Identity, UploadedJar } from "../types";

export class JarApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
  }
}

async function jarFetch(user: string | undefined, path: string, opts: RequestInit = {}): Promise<unknown> {
  const res = await fetch(path, { ...opts, headers: { ...headers(user), ...(opts.headers || {}) } });
  const text = await res.text();
  let body: Record<string, unknown> = {};
  if (text) {
    try {
      body = JSON.parse(text) as Record<string, unknown>;
    } catch {
      body = { message: text };
    }
  }
  if (!res.ok) {
    const msg =
      (Array.isArray(body.errors) && body.errors.join("; ")) ||
      (body.error as string) ||
      (body.message as string) ||
      `${res.status} ${res.statusText}`;
    throw new JarApiError(msg, res.status);
  }
  return body;
}

interface JarsWire {
  files?: { id?: string; name?: string; uploaded?: number; entry?: { name?: string }[] }[];
}

export async function jars(id: Identity): Promise<UploadedJar[]> {
  const r = (await jarFetch(id.user, "/jars")) as JarsWire;
  return (r.files ?? []).map((f) => ({
    id:
      f.id ||
      String(f.name || "")
        .split("/")
        .pop() ||
      "",
    name: f.name || f.id || "",
    uploaded: f.uploaded ?? 0,
    entryClass: (f.entry?.length === 1 && f.entry[0].name) || null,
  }));
}

export async function uploadJar(id: Identity, file: File): Promise<void> {
  const fd = new FormData();
  // The multipart field name Flink expects; the browser sets the Content-Type + boundary.
  fd.append("jarfile", file, file.name);
  await jarFetch(id.user, "/jars/upload", { method: "POST", body: fd });
}

export interface RunJarOptions {
  entryClass?: string;
  programArgs?: string;
  parallelism?: number;
  savepointPath?: string;
}

/** Runs an uploaded jar; resolves to the new job's id. */
export async function runJar(id: Identity, jarId: string, opts: RunJarOptions): Promise<string> {
  const r = (await jarFetch(id.user, `/jars/${encodeURIComponent(jarId)}/run`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(opts),
  })) as { jobid?: string };
  return r.jobid ?? "";
}

export async function deleteJar(id: Identity, jarId: string): Promise<void> {
  await jarFetch(id.user, `/jars/${encodeURIComponent(jarId)}`, { method: "DELETE" });
}
