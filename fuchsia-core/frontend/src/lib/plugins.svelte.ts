// UI plugin API — lets external modules contribute new views (e.g. a "jg viewer") without forking the
// app. A plugin adds a sidebar entry and a view; the shell renders it like a built-in section. Plugins
// register at build time (imported into the SPA) OR at runtime (loaded from a jar via window.Fuchsia).
import type { Identity } from "./types";
import type { PluginView } from "./plugin-view";

export interface FuchsiaUiPlugin {
  /** Unique id; also the nav "section" the shell switches to. */
  id: string;
  label: string;
  /** Optional icon key understood by the Sidebar; falls back to a generic glyph. */
  icon?: string;
  /** The view, rendered in the content area: a Svelte component or a runtime mount function. */
  view: PluginView;
  /** Optional visibility gate — hide the plugin for identities that shouldn't see it. */
  visible?: (identity: Identity) => boolean;
  /** Sort order among plugins (lower first). */
  order?: number;
}

// Reactive so the Sidebar/shell update if a plugin registers after first paint (e.g. async load).
const registry = $state<FuchsiaUiPlugin[]>([]);

/** Register a UI plugin. Idempotent by id. Call at startup or after importing a remote module. */
export function registerPlugin(plugin: FuchsiaUiPlugin): void {
  if (registry.some((p) => p.id === plugin.id)) return;
  registry.push(plugin);
  registry.sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
}

/** Registered plugins, optionally filtered by what the given identity may see. */
export function uiPlugins(identity?: Identity | null): FuchsiaUiPlugin[] {
  return registry.filter((p) => !identity || !p.visible || p.visible(identity));
}
