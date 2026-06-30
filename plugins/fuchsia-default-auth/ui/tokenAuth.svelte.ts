// Token-auth — the FRONTEND half of the :default-auth plugin (its backend half is TokenAuthorizer).
// Stores the security token (the one the server logs at startup), sends it as a Bearer credential on
// every request, and lets the UI prompt for it. Imports the host's plugin API via the `$lib` alias.
import { api } from "$lib/api";
import { refreshCredentials } from "$lib/auth-state.svelte";
import type { AuthProvider } from "$lib/auth-provider";
import type { Identity } from "$lib/types";

const KEY = "fuchsia-token";

const store = $state({ token: read() });

function read(): string {
  try {
    return localStorage.getItem(KEY) ?? "";
  } catch {
    return "";
  }
}

export function token(): string {
  return store.token;
}

export function hasToken(): boolean {
  return store.token.length > 0;
}

/** Set (or clear, with "") the security token, persist it, and trigger a re-auth. */
export function setToken(value: string): void {
  store.token = value.trim();
  try {
    if (store.token) localStorage.setItem(KEY, store.token);
    else localStorage.removeItem(KEY);
  } catch {
    /* ignore storage failures */
  }
  refreshCredentials();
}

export function clearToken(): void {
  setToken("");
}

export const tokenAuthProvider: AuthProvider = {
  name: "token",
  currentIdentity: (): Promise<Identity> => api.me(),
  authHeaders: () => {
    const h: Record<string, string> = {};
    if (store.token) h.Authorization = `Bearer ${store.token}`;
    return h;
  },
};
