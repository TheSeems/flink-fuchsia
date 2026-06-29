// UI plugin API — external modules contribute a sidebar entry + view, rendered like a built-in section.
// Plugins register at build time (imported into the SPA) or at runtime (jar-loaded via window.Fuchsia).
import type { Identity } from "./types";
import type { PluginView } from "./plugin-view";

export interface FuchsiaUiPlugin {
  /** Unique id; also the nav "section" the shell switches to (for rendered views). */
  id: string;
  label: string;
  /** Optional icon key understood by the Sidebar; falls back to a generic glyph. */
  icon?: string;
  /** The view: a component/mount/html/iframe rendered in the content area, or a LinkView that opens a URL. */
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

// A logs provider replaces the built-in Logs section in place (mirrors registerAuthPlugin). Its view
// renders instead of LogsView, or is a LinkView that opens an external logs UI in a new tab.
export interface LogsProvider {
  /** Nav label; defaults to "Logs". */
  label?: string;
  /** Nav icon key; defaults to "logs". */
  icon?: string;
  /** A rendered view (replaces LogsView) or a LinkView (turns the Logs entry into a launcher). */
  view: PluginView;
}

const logsSlot = $state<{ provider: LogsProvider | null }>({ provider: null });

/** Replace the built-in Logs section. Last registration wins. */
export function registerLogsPlugin(provider: LogsProvider): void {
  logsSlot.provider = provider;
}

/** The active logs provider, or null when the built-in LogsView should be used. */
export function activeLogsProvider(): LogsProvider | null {
  return logsSlot.provider;
}
