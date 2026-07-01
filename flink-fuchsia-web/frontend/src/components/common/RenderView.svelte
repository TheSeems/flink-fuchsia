<script lang="ts">
  import type { Component } from "svelte";
  import type { Identity } from "../../lib/types";
  import { isHtmlView, isIframeView, isMountView, type PluginView, type ViewProps } from "../../lib/plugin-view";
  import { settings } from "../../lib/settings.svelte";

  let { view, identity }: { view: PluginView; identity: Identity } = $props();

  let host = $state<HTMLElement>();
  let frame = $state<HTMLIFrameElement>();
  const custom = $derived(isMountView(view) || isHtmlView(view));

  // Iframes don't inherit <html data-theme>: initial theme rides in the src hash (no first-paint
  // flash), later toggles push via postMessage. A cooperating page reads #__fuchsiaTheme=… + the msg.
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
      // Plugin HTML views own `host` — innerHTML is the mount mechanism, not Svelte-managed DOM.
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
  <!-- same-origin lets the view call the gated API; escape-sandbox popup allows an SSO redirect that refuses framing. -->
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
