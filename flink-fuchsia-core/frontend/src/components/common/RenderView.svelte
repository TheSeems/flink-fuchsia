<script lang="ts">
  // Renders a plugin view: a Svelte component, a mount function, or an HTML string/template.
  import type { Component } from "svelte";
  import type { Identity } from "../../lib/types";
  import { isHtmlView, isIframeView, isMountView, type PluginView, type ViewProps } from "../../lib/plugin-view";
  import { settings } from "../../lib/settings.svelte";

  let { view, identity }: { view: PluginView; identity: Identity } = $props();

  let host = $state<HTMLElement>();
  let frame = $state<HTMLIFrameElement>();
  const custom = $derived(isMountView(view) || isHtmlView(view));

  // Plugin iframes don't inherit the host's <html data-theme>, so we hand the theme over: the initial
  // value rides in the src hash (no first-paint flash), later toggles are pushed via postMessage (no
  // reload). A cooperating page reads #__fuchsiaTheme=… and listens for { type: "fuchsia-theme" }.
  const initialTheme = settings.dark ? "dark" : "light";
  const framedSrc = $derived(isIframeView(view) ? withTheme(view.src, initialTheme) : "");

  function withTheme(src: string, theme: string): string {
    // In the hash, so it never hits the server.
    return `${src}${src.includes("#") ? "&" : "#"}__fuchsiaTheme=${theme}`;
  }

  function pushTheme(): void {
    const theme = settings.dark ? "dark" : "light";
    frame?.contentWindow?.postMessage({ type: "fuchsia-theme", theme }, location.origin);
  }

  $effect(() => {
    void settings.dark; // re-push on every theme flip
    pushTheme();
  });

  $effect(() => {
    if (!host) return;
    const props: ViewProps = { identity };
    if (isMountView(view)) {
      const cleanup = view.mount(host, props);
      return typeof cleanup === "function" ? cleanup : undefined;
    }
    if (isHtmlView(view)) {
      // Plugin HTML views own their host element's contents — injecting/clearing innerHTML is the mount
      // mechanism, not Svelte-managed DOM (Svelte never renders into `host`).
      // eslint-disable-next-line svelte/no-dom-manipulating
      host.innerHTML = typeof view.html === "function" ? view.html(props) : view.html;
      return () => {
        // eslint-disable-next-line svelte/no-dom-manipulating
        if (host) host.innerHTML = "";
      };
    }
  });
</script>

{#if isIframeView(view)}
  <!-- Sandbox the plugin view, granting only what embedded apps need: scripts + same-origin to call
       the gated API, forms, and popups (incl. escape-sandbox, for an SSO redirect that refuses framing). -->
  <iframe
    bind:this={frame}
    class="plugin-frame"
    src={framedSrc}
    title="plugin view"
    onload={pushTheme}
    sandbox="allow-scripts allow-same-origin allow-forms allow-popups allow-popups-to-escape-sandbox"
  ></iframe>
{:else if custom}
  <div class="mount-host" bind:this={host}></div>
{:else}
  {@const Comp = view as Component<ViewProps>}
  <Comp {identity} />
{/if}

<style>
  .mount-host {
    display: contents;
  }
  .plugin-frame {
    flex: 1;
    width: 100%;
    min-height: 0;
    border: 0;
    background: var(--canvas);
  }
</style>
