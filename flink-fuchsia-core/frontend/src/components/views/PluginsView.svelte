<script lang="ts">
  import type { Identity, PluginInfo } from "../../lib/types";
  import { api } from "../../lib/api";
  import { uiPlugins } from "../../lib/plugins.svelte";
  import { activeAuthPlugin } from "../../lib/auth-registry.svelte";
  import Readout from "../common/Readout.svelte";
  import Table from "../../lib/ui/Table.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";

  let { identity }: { identity: Identity } = $props();

  let server = $state<PluginInfo[]>([]);
  let backendAuthorizer = $state("");
  $effect(() => {
    api
      .plugins(identity)
      .then((r) => {
        server = r.plugins;
        backendAuthorizer = r.authorizer;
      })
      .catch(() => {});
  });

  const views = $derived(uiPlugins(identity));
  const auth = $derived(activeAuthPlugin());
</script>

<div class="page">
  <h2>Plugins</h2>

  <div class="metrics">
    <MetricStrip>
      <Readout label="Authorizer" value={backendAuthorizer || "—"} sub="active backend (lib/)" accent />
      <Readout label="Server plugins" value={String(server.length)} sub="discovered in lib/" />
      <Readout label="UI views" value={String(views.length)} sub="loaded" />
    </MetricStrip>
  </div>

  <div class="section-h"><span class="eyebrow">Installed (server plugins)</span></div>
  <Table>
    <thead><tr><th class="l">Id</th><th class="l">Name</th><th>Ships UI</th></tr></thead>
    <tbody>
      {#if server.length === 0}
        <tr><td colspan="3" class="empty">No server plugins installed. Drop a plugin jar in Flink's <code>lib/</code>.</td></tr>
      {/if}
      {#each server as p}
        <tr>
          <td class="l num">{p.id}</td>
          <td class="l">{p.name}</td>
          <td
            >{#if p.ui}<span class="tag">UI</span>{:else}—{/if}</td
          >
        </tr>
      {/each}
    </tbody>
  </Table>

  <div class="section-h mt"><span class="eyebrow">UI views (registered in the shell)</span></div>
  <Table>
    <thead><tr><th class="l">Id</th><th class="l">Label</th></tr></thead>
    <tbody>
      {#if views.length === 0}
        <tr><td colspan="2" class="empty">No plugin views loaded.</td></tr>
      {/if}
      {#each views as v}
        <tr><td class="l num">{v.id}</td><td class="l">{v.label}</td></tr>
      {/each}
    </tbody>
  </Table>

  <div class="section-h mt"><span class="eyebrow">Authentication</span></div>
  <Table>
    <tbody>
      <tr
        ><td class="l key">Backend authorizer</td><td class="l num"
          >{backendAuthorizer || "—"}<span class="muted"> — the lib/ jar that enforces access</span></td
        ></tr
      >
      <tr
        ><td class="l key">Frontend provider</td><td class="l num"
          >{auth?.provider.name ?? "—"}{auth?.isDefault ? "  (default)" : ""}<span class="muted">
            — what the UI sends as credentials</span
          ></td
        ></tr
      >
    </tbody>
  </Table>
</div>

<style>
  .page {
    padding: 26px 30px 44px;
    overflow-y: auto;
    flex: 1;
  }
  h2 {
    font-family: var(--display);
    font-size: 19px;
    font-weight: 600;
    margin: 0 0 18px;
    letter-spacing: -0.01em;
  }
  .metrics {
    margin-bottom: 24px;
  }
  .section-h {
    margin-bottom: 12px;
  }
  .section-h.mt {
    margin-top: 26px;
  }
  /* Plugin-specific cell rules layered over the shared <Table> chrome (slotted, so :global). */
  .page :global(td.key) {
    color: var(--ink);
    width: 30%;
  }
  .page :global(td.empty) {
    text-align: center;
    color: var(--ink-3);
    padding: 22px;
  }
  .page :global(td.empty code) {
    font-family: var(--mono);
  }
  .muted {
    font-family: var(--body);
    color: var(--ink-3);
    font-size: 11.5px;
  }
  .tag {
    font-family: var(--mono);
    font-size: 9.5px;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: var(--accent);
    background: var(--accent-soft);
    padding: 1px 6px;
    border-radius: 999px;
  }
</style>
