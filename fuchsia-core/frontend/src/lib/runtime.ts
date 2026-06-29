// The runtime plugin bridge. Jar-shipped plugins are a separate bundle and can't import the host's
// registry singletons, so the host publishes the registration API on `window.Fuchsia`. At startup we
// fetch the plugin manifest and dynamically import each module URL, which self-registers — a true
// drop-in, no SPA rebuild.
import { registerPlugin, registerLogsPlugin } from "./plugins.svelte";
import { registerAuthPlugin } from "./auth-registry.svelte";

export interface FuchsiaRuntime {
  registerPlugin: typeof registerPlugin;
  registerAuthPlugin: typeof registerAuthPlugin;
  /** Replace the built-in Logs section with a plugin's view or launcher. */
  registerLogsPlugin: typeof registerLogsPlugin;
}

declare global {
  interface Window {
    Fuchsia?: FuchsiaRuntime;
  }
}

/** Publish the registration API for runtime-loaded plugins. Call before loading any plugin module. */
export function exposeRuntime(): void {
  window.Fuchsia = { registerPlugin, registerAuthPlugin, registerLogsPlugin };
}

interface Manifest {
  modules?: string[];
}

/**
 * Fetch the plugin manifest and import each module (each self-registers via window.Fuchsia). Failures
 * are isolated per module and never block the app; safe to call after mount (registries are reactive).
 */
export async function loadServerPlugins(): Promise<void> {
  let manifest: Manifest;
  try {
    const res = await fetch("/fuchsia/plugins", { headers: { Accept: "application/json" } });
    if (!res.ok) return;
    manifest = (await res.json()) as Manifest;
  } catch {
    return; // no manifest endpoint / offline — nothing to load
  }
  await Promise.all(
    (manifest.modules ?? []).map(async (url) => {
      try {
        await import(/* @vite-ignore */ url);
      } catch (e) {
        console.error(`[fuchsia] failed to load plugin module ${url}:`, e);
      }
    }),
  );
}
