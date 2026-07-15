// Runtime plugin bridge. Jar-shipped plugins are a separate bundle and can't import the host's registry
// singletons, so the host publishes the registration API on `window.Fuchsia`; each imported module
// self-registers.
import { registerPlugin, registerLogsPlugin } from "./plugins.svelte";
import { registerAuthPlugin, activeProvider } from "./auth-registry.svelte";

export interface FuchsiaRuntime {
  registerPlugin: typeof registerPlugin;
  registerAuthPlugin: typeof registerAuthPlugin;
  /** Replace the built-in Logs section with a plugin's view or launcher. */
  registerLogsPlugin: typeof registerLogsPlugin;
  /** Credentials for the current caller — attach to gated Fuchsia/Flink API calls from a plugin. */
  authHeaders: () => Record<string, string>;
}

declare global {
  interface Window {
    Fuchsia?: FuchsiaRuntime;
  }
}

/** Publish the registration API for runtime-loaded plugins. Call before loading any plugin module. */
export function exposeRuntime(): void {
  window.Fuchsia = {
    registerPlugin,
    registerAuthPlugin,
    registerLogsPlugin,
    authHeaders: () => activeProvider().authHeaders(),
  };
}

interface Manifest {
  modules?: string[];
  styles?: string[];
}

/** Insert a stylesheet link (deduped by href), resolving when loaded so modules never render unstyled. */
function loadStyle(url: string): Promise<void> {
  return new Promise((resolve) => {
    const href = new URL(url, location.origin).href;
    if (document.querySelector(`link[rel="stylesheet"][href="${href}"]`)) return resolve();
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href = href;
    link.onload = () => resolve();
    link.onerror = () => {
      console.error(`[fuchsia] failed to load plugin stylesheet ${url}`);
      resolve(); // a broken stylesheet must not block the plugin's module
    };
    document.head.append(link);
  });
}

/**
 * Fetch the plugin manifest, link declared stylesheets, then import each module (each self-registers).
 * Failures are isolated per style/module and never block the app; safe to call after mount
 * (registries are reactive).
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
  await Promise.all((manifest.styles ?? []).map(loadStyle));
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
