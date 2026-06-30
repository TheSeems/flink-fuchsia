<script lang="ts">
  // Checkpoints tab: counts, state-size/duration trends, and the checkpoint history. Loads its own data.
  import type { Identity, JobDetail } from "../../lib/types";
  import { api } from "../../lib/api";
  import { polled } from "../../lib/resource.svelte";
  import { bytes, duration, ago } from "../../lib/format";
  import Readout from "../common/Readout.svelte";
  import Sparkline from "../common/Sparkline.svelte";
  import Table from "../../lib/ui/Table.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";

  let { job, identity, now }: { job: JobDetail; identity: Identity; now: number } = $props();

  const cpRes = polled(() => api.jobCheckpoints(identity, job.id));
  const checkpoints = $derived(cpRes.current);
  // Oldest→newest for the trend sparklines.
  const cpHistory = $derived(checkpoints ? [...checkpoints.history].sort((a, b) => a.triggerTimestamp - b.triggerTimestamp) : []);
</script>

<div class="metrics">
  <MetricStrip>
    <Readout label="Interval" value={job.checkpoint.intervalMs === 0 ? "off" : duration(job.checkpoint.intervalMs)} sub="configured" />
    <Readout label="Completed" value={String(checkpoints?.counts.completed ?? 0)} sub="since start" />
    <Readout label="Failed" value={String(checkpoints?.counts.failed ?? 0)} sub="since start" />
    <Readout label="Restored" value={String(checkpoints?.counts.restored ?? 0)} sub="on recovery" />
  </MetricStrip>
</div>

{#if cpHistory.length >= 2}
  <div class="trends">
    <div class="trend">
      <span class="eyebrow">State size</span>
      <Sparkline values={cpHistory.map((c) => c.stateSize)} color="var(--accent)" fill width={260} height={44} />
      <span class="trend-now num">{bytes(cpHistory[cpHistory.length - 1].stateSize)}</span>
    </div>
    <div class="trend">
      <span class="eyebrow">Duration</span>
      <Sparkline values={cpHistory.map((c) => c.durationMs)} color="var(--info)" fill width={260} height={44} />
      <span class="trend-now num">{(cpHistory[cpHistory.length - 1].durationMs / 1000).toFixed(1)} s</span>
    </div>
  </div>
{/if}

<div class="pane mt">
  <Table>
    <thead>
      <tr><th class="l">ID</th><th>Status</th><th class="r">Triggered</th><th class="r">Duration</th><th class="r">Size</th></tr>
    </thead>
    <tbody>
      {#if !checkpoints}
        <tr><td colspan="5" class="empty-row">Loading checkpoints…</td></tr>
      {:else if checkpoints.history.length === 0}
        <tr><td colspan="5" class="empty-row">No checkpoints have been triggered for this job.</td></tr>
      {/if}
      {#each [...(checkpoints?.history ?? [])].sort((a, b) => b.triggerTimestamp - a.triggerTimestamp) as c}
        <tr>
          <td class="l num">{c.id}{#if c.isSavepoint}<span class="sp-tag">savepoint</span>{/if}</td>
          <td>
            {#if c.status === "COMPLETED"}<span class="ok-tag">Completed</span>
            {:else if c.status === "IN_PROGRESS"}<span class="prog-tag">In progress</span>
            {:else}<span class="fail-tag">{c.status.charAt(0) + c.status.slice(1).toLowerCase()}</span>{/if}
          </td>
          <td class="r num">{ago(c.triggerTimestamp, now)}</td>
          <td class="r num">{c.durationMs ? (c.durationMs / 1000).toFixed(1) + " s" : "—"}</td>
          <td class="r num">{c.stateSize ? bytes(c.stateSize) : "—"}</td>
        </tr>
      {/each}
    </tbody>
  </Table>
</div>

<style>
  .metrics {
    margin-bottom: 26px;
  }
  .trends {
    display: flex;
    gap: 14px;
    margin-bottom: 16px;
    flex-wrap: wrap;
  }
  .trend {
    flex: 1;
    min-width: 220px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 14px 16px;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
  }
  .trend-now {
    font-size: 13px;
    font-weight: 600;
    color: var(--ink);
  }
  .pane.mt {
    margin-top: 16px;
  }
  .pane :global(.empty-row) {
    text-align: center;
    color: var(--ink-3);
    padding: 28px;
    font-size: 13px;
  }
  .ok-tag {
    color: var(--ok);
    font-size: 11.5px;
    font-weight: 500;
  }
  .prog-tag {
    color: var(--info);
    font-size: 11.5px;
    font-weight: 500;
  }
  .fail-tag {
    color: var(--danger);
    font-size: 11.5px;
    font-weight: 500;
  }
  .sp-tag {
    margin-left: 8px;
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
