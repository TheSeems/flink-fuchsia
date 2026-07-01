<script lang="ts">
  import type { ClusterInfo, ClusterOverview, ConfigEntry, Identity } from "$lib/types";
  import { can } from "$lib/auth";
  import { api } from "$lib/api";
  import Readout from "../common/Readout.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";
  import Table from "../../lib/ui/Table.svelte";

  let { overview, config, identity }: { overview: ClusterOverview; config: ConfigEntry[]; identity: Identity } = $props();

  const editable = $derived(can(identity, "admin"));

  // Host + leader come from the Fuchsia server (it runs inside the leading JobManager).
  let cluster = $state<ClusterInfo | null>(null);
  $effect(() => {
    api
      .cluster(identity)
      .then((c) => (cluster = c))
      .catch(() => {});
  });

  const map = $derived(Object.fromEntries(config.map((c) => [c.key, c.value])));
  const pick = (keys: string[], fallback: string) => keys.map((k) => map[k]).find((v) => v != null) ?? fallback;

  const ha = $derived(pick(["high-availability.type", "high-availability"], "none (standalone)"));
  const backend = $derived(pick(["state.backend.type", "state.backend"], "hashmap (in-memory)"));
  const cpDir = $derived(pick(["state.checkpoints.dir", "execution.checkpointing.storage"], "jobmanager"));
  const cpInterval = $derived(pick(["execution.checkpointing.interval"], "disabled"));
  const cpStorage = $derived(cpDir.includes("://") ? cpDir.split("://")[0] : cpDir);
</script>

<div class="page">
  <h2>Job Manager</h2>

  <div class="metrics">
    <MetricStrip>
      <Readout
        label="Current host"
        value={cluster?.host ?? "—"}
        sub={cluster ? cluster.hostname : "job manager"}
        title={cluster?.hostname ?? ""}
      />
      <Readout
        label="Current leader"
        value={cluster?.leaderAddress ?? "—"}
        sub={cluster ? (cluster.isLeader ? "this node — leading" : "remote") : "leader election"}
        title={cluster ? cluster.hostname + ":" + cluster.rpcEndpoint.split(":").pop() : ""}
        accent
      />
      <Readout label="High availability" value={cluster?.haMode ?? ha} sub="leader election" />
    </MetricStrip>
  </div>

  <div class="metrics">
    <MetricStrip>
      <Readout label="Version" value={overview.flinkVersion} sub="Apache Flink" />
      <Readout label="State backend" value={backend} sub="snapshots" />
      <Readout label="Checkpoints" value={cpInterval} sub="to {cpStorage}" />
    </MetricStrip>
  </div>

  <div class="section-h">
    <span class="eyebrow">Configuration</span>
    {#if !editable}<span class="ro">Read only for your role</span>{/if}
  </div>
  <Table>
    <thead><tr><th class="l">Key</th><th class="l">Value</th></tr></thead>
    <tbody>
      {#each config as c}
        <tr><td class="l num key">{c.key}</td><td class="l num val">{c.value}</td></tr>
      {/each}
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
  /* MetricStrip has no margin of its own; this wrapper spaces each strip. */
  .metrics {
    margin-bottom: 24px;
  }
  .section-h {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
  .ro {
    font-size: 11px;
    color: var(--ink-3);
  }
  /* Fixed layout so the value column gets the majority (~2/3); keys are shorter and wrap within their
     column if long. Top-align so the key sits at a tall value's first line, and break long unbroken
     tokens (e.g. env.java.opts.all) instead of overflowing. */
  .page :global(table) {
    table-layout: fixed;
  }
  th:first-child {
    width: 34%;
  }
  td.key {
    color: var(--ink);
    vertical-align: top;
    overflow-wrap: anywhere;
  }
  td.val {
    vertical-align: top;
    overflow-wrap: anywhere;
  }
</style>
