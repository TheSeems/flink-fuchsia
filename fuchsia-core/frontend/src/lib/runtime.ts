// The runtime plugin bridge. Plugins shipped in a jar can't `import` the host's registry singletons
// (they're a separate bundle), so the host publishes the registration API on `window.Fuchsia`, and a
// plugin's JS calls it. At startup we fetch the server's plugin manifest and dynamically import each
// module URL — the imported module registers itself via window.Fuchsia. This is what makes a jar a
// true drop-in: no SPA rebuild.
import { registerPlugin } from "./plugins.svelte";
import { registerAuthPlugin } from "./auth-registry.svelte";

export interface FuchsiaRuntime {
  registerPlugin: typeof registerPlugin;
  registerAuthPlugin: typeof registerAuthPlugin;
}

declare global {
  interface Window {
    Fuchsia?: FuchsiaRuntime;
  }
}

/** Publish the registration API for runtime-loaded plugins. Call before loading any plugin module. */
export function exposeRuntime(): void {
  window.Fuchsia = { registerPlugin, registerAuthPlugin };
}

interface Manifest {
  modules?: string[];
}

/**
 * Fetch the server's plugin manifest and import each module (which self-registers via window.Fuchsia).
 * Failures are isolated per module and never block the app. Safe to call after mount — the registries
 * are reactive, so late registrations still surface in the UI.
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
