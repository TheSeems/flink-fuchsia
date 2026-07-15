// Auth plugin registry. A plugin pairs a credential/identity provider with an optional account-menu
// control. The built-in token module registers as default; any non-default plugin (SSO, login+password)
// wins — so the token provider is used ONLY when nothing else provides auth.
import type { AuthProvider } from "./auth-provider";
import { defaultAuthProvider } from "./auth-provider";
import type { PluginView } from "./plugin-view";

/**
 * A static, non-interactive label shown in place of the sidebar identity chip — for authorizers where
 * per-user identity is meaningless. `hint` is shown on hover. `tone` becomes a `tone-<name>` class on
 * the badge: `danger` is host-styled red to flag a risky mode (e.g. unrestricted access); plugins may
 * pass a custom tone and style `.id-badge.tone-<name>` from their own stylesheet.
 */
export interface IdentityBadgeSpec {
  label: string;
  hint?: string;
  tone?: "neutral" | "danger" | (string & {});
}

export interface AuthPlugin {
  id: string;
  provider: AuthProvider;
  /** Optional account-menu control: a Svelte component or a runtime mount function (token prompt, login…). */
  control?: PluginView;
  /** Marks the built-in fallback; any non-default plugin wins. */
  isDefault?: boolean;
  /** Replaces the sidebar identity chip with a host-rendered badge (see {@link IdentityBadgeSpec}). */
  identityBadge?: IdentityBadgeSpec;
}

const registry = $state<AuthPlugin[]>([]);

export function registerAuthPlugin(plugin: AuthPlugin): void {
  if (registry.some((p) => p.id === plugin.id)) return;
  registry.push(plugin);
}

/** The active auth plugin: a custom (non-default) one if present, else the default fallback. */
export function activeAuthPlugin(): AuthPlugin | undefined {
  return registry.find((p) => !p.isDefault) ?? registry.find((p) => p.isDefault);
}

/** The active credential/identity provider — used by the API layer and the bootstrap. */
export function activeProvider(): AuthProvider {
  return activeAuthPlugin()?.provider ?? defaultAuthProvider;
}
