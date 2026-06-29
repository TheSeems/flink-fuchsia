<script lang="ts">
  import type { ClusterInfo, ClusterOverview, ConfigEntry, Identity } from "../lib/types";
  import { can } from "../lib/auth";
  import { api } from "../lib/api";
  import Readout from "./Readout.svelte";

  let {
    overview,
    config,
    identity,
  }: { overview: ClusterOverview; config: ConfigEntry[]; identity: Identity } = $props();

  const editable = $derived(can(identity, "admin"));

  // Host + leader come from the Fuchsia server (it runs inside the leading JobManager, so it knows).
  let cluster = $state<ClusterInfo | null>(null);
  $effect(() => {
    api.cluster(identity).then((c) => (cluster = c)).catch(() => {});
  });

  // Real values, read from the cluster configuration — no placeholders.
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

  <div class="strip">
    <Readout label="Current host" value={cluster?.host ?? "—"} sub={cluster ? cluster.hostname : "job manager"} title={cluster?.hostname ?? ""} />
    <Readout
      label="Current leader"
      value={cluster?.leaderAddress ?? "—"}
      sub={cluster ? (cluster.isLeader ? "this node — leading" : "remote") : "leader election"}
      title={cluster ? cluster.hostname + ":" + cluster.rpcEndpoint.split(":").pop() : ""}
      accent
    />
    <Readout label="High availability" value={cluster?.haMode ?? ha} sub="leader election" />
  </div>

  <div class="strip">
    <Readout label="Version" value={overview.flinkVersion} sub="Apache Flink" />
    <Readout label="State backend" value={backend} sub="snapshots" />
    <Readout label="Checkpoints" value={cpInterval} sub="to {cpStorage}" />
  </div>

  <div class="section-h">
    <span class="eyebrow">Configuration</span>
    {#if !editable}<span class="ro">Read only for your role</span>{/if}
  </div>
  <div class="table-wrap">
    <table>
      <thead><tr><th class="l">Key</th><th class="l">Value</th></tr></thead>
      <tbody>
        {#each config as c}
          <tr><td class="l num key">{c.key}</td><td class="l num val">{c.value}</td></tr>
        {/each}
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
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
  .ro {
    font-size: 11px;
    color: var(--ink-3);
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
    text-align: left;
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
  td {
    padding: 11px 16px;
    border-bottom: 1px solid var(--line);
    color: var(--ink-2);
  }
  tbody tr:last-child td {
    border-bottom: none;
  }
  tbody tr:hover {
    background: var(--sunken);
  }
  td.key {
    color: var(--ink);
    width: 42%;
  }
</style>
