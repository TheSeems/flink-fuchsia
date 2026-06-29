// What a plugin renders. Build-time plugins provide a Svelte Component; runtime (jar-loaded) plugins
// provide a framework-agnostic mount function, so they needn't share the host's Svelte instance.
import type { Component } from "svelte";
import type { Identity } from "./types";

export type ViewProps = { identity: Identity };

export interface MountView {
  /** Render into `target`; return a cleanup that tears it down. For interactive / framework UIs. */
  mount: (target: HTMLElement, props: ViewProps) => (() => void) | void;
}

export interface HtmlView {
  /** Plain HTML, or a function of props returning HTML (re-rendered when the identity changes). */
  html: string | ((props: ViewProps) => string);
}

export interface IframeView {
  /** URL of a standalone HTML page, embedded in a sandboxed iframe. Same-origin, so it can call the
   *  gated API (/fuchsia/me, /jobs/…) with the user's session. */
  src: string;
}

export interface LinkView {
  /** An external URL. Selecting the nav entry opens it in a new tab (with an ↗ indicator) instead of
   *  rendering — for dashboards behind their own SSO that can't be framed (e.g. Monium logs). */
  href: string;
}

export type PluginView = Component<ViewProps> | MountView | HtmlView | IframeView | LinkView;

export function isMountView(view: PluginView): view is MountView {
  return typeof view === "object" && view !== null && "mount" in view;
}

export function isHtmlView(view: PluginView): view is HtmlView {
  return typeof view === "object" && view !== null && "html" in view;
}

export function isIframeView(view: PluginView): view is IframeView {
  return typeof view === "object" && view !== null && "src" in view;
}

export function isLinkView(view: PluginView): view is LinkView {
  return typeof view === "object" && view !== null && "href" in view;
}
