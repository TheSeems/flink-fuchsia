// The auth provider contract — how the UI obtains the acting identity and what credentials it sends.
// Implementations live in auth plugins (see auth-registry); the default below trusts the server.
import { api } from "./api";
import type { Identity } from "./types";

export interface AuthProvider {
  name: string;
  /**
   * Resolve the current identity. May read a same-domain session cookie, hit an SSO endpoint, or
   * defer to the server. Throwing signals "not authenticated" and surfaces the connection screen.
   */
  currentIdentity(): Promise<Identity>;
  /**
   * Credentials attached to EVERY gated request (Fuchsia's `/fuchsia/*` and the forwarded Flink REST
   * API alike) — e.g. a bearer token a matching backend `FuchsiaAuthorizer` validates. `actingUser`
   * is the demo persona, if any.
   */
  authHeaders(actingUser?: string): Record<string, string>;
}

/** Fallback when no auth plugin is registered: the server authenticated us; trust /fuchsia/me. */
export const defaultAuthProvider: AuthProvider = {
  name: "server",
  currentIdentity: () => api.me(),
  authHeaders: (actingUser) => {
    const h: Record<string, string> = {};
    if (actingUser) h["X-Fuchsia-User"] = actingUser;
    return h;
  },
};
