// Auth headers + a typed GET. Credentials come from the active auth provider and ride EVERY request, so
// the server enforces RBAC on both /fuchsia/* and the forwarded Flink REST API.
import { activeProvider } from "../auth-registry.svelte";

export function headers(user?: string): Record<string, string> {
  return { Accept: "application/json", ...activeProvider().authHeaders(user) };
}

export async function get<T>(path: string, user?: string): Promise<T> {
  const res = await fetch(path, { headers: headers(user) });
  if (!res.ok) throw new Error(`${path} -> ${res.status}`);
  return res.json() as Promise<T>;
}
