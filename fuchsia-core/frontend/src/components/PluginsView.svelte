<script lang="ts">
  import type { Identity, PluginInfo } from "../lib/types";
  import { api } from "../lib/api";
  import { uiPlugins } from "../lib/plugins.svelte";
  import { activeAuthPlugin } from "../lib/auth-registry.svelte";
  import Readout from "./Readout.svelte";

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

  <div class="strip">
    <Readout label="Authorizer" value={backendAuthorizer || "—"} sub="active backend (lib/)" accent />
    <Readout label="Server plugins" value={String(server.length)} sub="discovered in lib/" />
    <Readout label="UI views" value={String(views.length)} sub="loaded" />
  </div>

  <div class="section-h"><span class="eyebrow">Installed (server plugins)</span></div>
  <div class="table-wrap">
    <table>
      <thead><tr><th class="l">Id</th><th class="l">Name</th><th class="r">Ships UI</th></tr></thead>
      <tbody>
        {#if server.length === 0}
          <tr><td colspan="3" class="empty">No server plugins installed. Drop a plugin jar in Flink's <code>lib/</code>.</td></tr>
        {/if}
        {#each server as p}
          <tr>
            <td class="l num">{p.id}</td>
            <td class="l">{p.name}</td>
            <td class="r">{#if p.ui}<span class="tag">UI</span>{:else}—{/if}</td>
          </tr>
        {/each}
      </tbody>
    </table>
  </div>

  <div class="section-h mt"><span class="eyebrow">UI views (registered in the shell)</span></div>
  <div class="table-wrap">
    <table>
      <thead><tr><th class="l">Id</th><th class="l">Label</th></tr></thead>
      <tbody>
        {#if views.length === 0}
          <tr><td colspan="2" class="empty">No plugin views loaded.</td></tr>
        {/if}
        {#each views as v}
          <tr><td class="l num">{v.id}</td><td class="l">{v.label}</td></tr>
        {/each}
      </tbody>
    </table>
  </div>

  <div class="section-h mt"><span class="eyebrow">Authentication</span></div>
  <div class="table-wrap">
    <table>
      <tbody>
        <tr><td class="l key">Backend authorizer</td><td class="l num">{backendAuthorizer || "—"}<span class="muted"> — the lib/ jar that enforces access</span></td></tr>
        <tr><td class="l key">Frontend provider</td><td class="l num">{auth?.provider.name ?? "—"}{auth?.isDefault ? "  (default)" : ""}<span class="muted"> — what the UI sends as credentials</span></td></tr>
      </tbody>
    </table>
  </div>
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
  .strip {
    display: flex;
    align-items: stretch;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
    margin-bottom: 24px;
  }
  .strip > :global(.cell + .cell) {
    border-left: 1px solid var(--line);
  }
  .section-h {
    margin-bottom: 12px;
  }
  .section-h.mt {
    margin-top: 26px;
  }
  .table-wrap {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  table {
    width: 100%;
    border-collapse: collapse;
    font-size: 12.5px;
  }
  th {
    text-align: right;
    padding: 10px 16px;
    font-family: var(--mono);
    font-size: 10.5px;
    font-weight: 500;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: var(--ink-3);
    background: var(--sunken);
    border-bottom: 1px solid var(--line);
  }
  th.l {
    text-align: left;
  }
  th.r {
    text-align: right;
  }
  td {
    padding: 11px 16px;
    border-bottom: 1px solid var(--line);
    color: var(--ink-2);
    text-align: right;
  }
  td.l {
    text-align: left;
  }
  td.key {
    color: var(--ink);
    width: 30%;
  }
  tbody tr:last-child td {
    border-bottom: none;
  }
  tbody tr:hover {
    background: var(--sunken);
  }
  .empty {
    text-align: center !important;
    color: var(--ink-3);
    padding: 22px;
  }
  .empty code,
  td .num + * {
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
