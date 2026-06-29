<script lang="ts">
  // Renders a plugin view: a Svelte component (build-time plugin), a mount function, or an HTML
  // string/template (runtime plugins). Mount/HTML views re-render when the identity changes.
  import type { Component } from "svelte";
  import type { Identity } from "../lib/types";
  import { isHtmlView, isIframeView, isMountView, type PluginView, type ViewProps } from "../lib/plugin-view";

  let { view, identity }: { view: PluginView; identity: Identity } = $props();

  let host = $state<HTMLElement>();
  const custom = $derived(isMountView(view) || isHtmlView(view));

  $effect(() => {
    if (!host) return;
    const props: ViewProps = { identity };
    if (isMountView(view)) {
      const cleanup = view.mount(host, props);
      return typeof cleanup === "function" ? cleanup : undefined;
    }
    if (isHtmlView(view)) {
      host.innerHTML = typeof view.html === "function" ? view.html(props) : view.html;
      return () => {
        if (host) host.innerHTML = "";
      };
    }
  });
</script>

{#if isIframeView(view)}
  <iframe class="plugin-frame" src={view.src} title="plugin view" sandbox="allow-scripts allow-same-origin"></iframe>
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
