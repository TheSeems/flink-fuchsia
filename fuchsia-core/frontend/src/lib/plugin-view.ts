// What a plugin renders. Two flavors so the same registry serves both worlds:
//  - build-time plugins (bundled into the SPA) provide a Svelte Component;
//  - runtime plugins (loaded from a jar at startup) provide a framework-agnostic mount function, so
//    they can bundle their own UI toolkit without sharing the host's Svelte instance.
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
  /** URL of a standalone HTML page the plugin ships (non-inline), embedded in a sandboxed iframe. The
   *  page is same-origin, so it can call the gated API (/fuchsia/me, /jobs/…) with the user's session. */
  src: string;
}

export type PluginView = Component<ViewProps> | MountView | HtmlView | IframeView;

export function isMountView(view: PluginView): view is MountView {
  return typeof view === "object" && view !== null && "mount" in view;
}

export function isHtmlView(view: PluginView): view is HtmlView {
  return typeof view === "object" && view !== null && "html" in view;
}

export function isIframeView(view: PluginView): view is IframeView {
  return typeof view === "object" && view !== null && "src" in view;
}
