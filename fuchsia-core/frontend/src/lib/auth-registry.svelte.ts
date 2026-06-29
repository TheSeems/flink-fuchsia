// Auth plugin registry. An auth plugin bundles a credential/identity provider with an optional
// account-menu control (token prompt, login form, sign-out button, …). The built-in token module registers
// as the default; a deployment's custom auth plugin (login+password, email, SSO) registers without
// `isDefault` and takes precedence — so the token provider is used ONLY when nothing else provides auth.
import type { AuthProvider } from "./auth-provider";
import { defaultAuthProvider } from "./auth-provider";
import type { PluginView } from "./plugin-view";

export interface AuthPlugin {
  id: string;
  provider: AuthProvider;
  /** Optional account-menu control: a Svelte component or a runtime mount function (token prompt, login…). */
  control?: PluginView;
  /** Marks the built-in fallback; any non-default plugin wins. */
  isDefault?: boolean;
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
