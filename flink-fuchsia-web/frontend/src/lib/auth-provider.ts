// The auth provider contract: how the UI gets the acting identity and what credentials it sends.
// Implementations live in auth plugins (see auth-registry); the default below trusts the server.
import { api } from "./api";
import type { Identity } from "./types";

export interface AuthProvider {
  name: string;
  /** Resolve the current identity (cookie / SSO / server). Throwing signals "not authenticated". */
  currentIdentity(): Promise<Identity>;
  /**
   * Credentials attached to EVERY gated request (/fuchsia/* and the forwarded Flink REST API alike),
   * e.g. a bearer token a matching backend `FuchsiaAuthorizer` validates. `actingUser` = demo persona.
   */
  authHeaders(actingUser?: string): Record<string, string>;
}

/** No auth plugin registered: the server already authenticated us; trust /fuchsia/me. */
export const defaultAuthProvider: AuthProvider = {
  name: "server",
  currentIdentity: () => api.me(),
  authHeaders: (actingUser) => {
    const h: Record<string, string> = {};
    if (actingUser) h["X-Fuchsia-User"] = actingUser;
    return h;
  },
};
