// Shared HTTP plumbing for the Flink/Fuchsia adapter: auth headers + a typed GET. Credentials come from
// the active auth provider (SSO / cookie token / the demo persona header), so they flow to both
// Fuchsia's endpoints and the forwarded Flink REST API, and the server enforces RBAC.
import { activeProvider } from "../auth-registry.svelte";

export function headers(user?: string): Record<string, string> {
  return { Accept: "application/json", ...activeProvider().authHeaders(user) };
}

export async function get<T>(path: string, user?: string): Promise<T> {
  const res = await fetch(path, { headers: headers(user) });
  if (!res.ok) throw new Error(`${path} -> ${res.status}`);
  return res.json() as Promise<T>;
}
