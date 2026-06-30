<script lang="ts">
  // Checkpoints tab: counts, state-size/duration trends, the checkpoint history, and a per-operator
  // detail for a selected checkpoint.
  import { untrack } from "svelte";
  import type { CheckpointConfig, CheckpointDetail, Identity, JobDetail } from "../../lib/types";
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

  // Checkpoint config is static for a job — fetch once per job (not on every poll, which would flicker).
  let cpConfig = $state<CheckpointConfig | null>(null);
  let cfgFor = "";
  $effect(() => {
    const jid = job.id;
    if (jid === cfgFor) return;
    cfgFor = jid;
    cpConfig = null;
    api
      .jobCheckpointConfig(identity, jid)
      .then((c) => {
        if (cfgFor === jid) cpConfig = c;
      })
      .catch(() => {});
  });

  // Selected checkpoint → its per-operator breakdown. Completed checkpoints are immutable, so this
  // depends only on the selection (job.id is read untracked) — no refetch/flicker on each poll.
  let selectedCp = $state<number | null>(null);
  let cpDetail = $state<CheckpointDetail | null>(null);
  let cpDetailErr = $state(false);
  $effect(() => {
    const cid = selectedCp;
    cpDetail = null;
    cpDetailErr = false;
    if (cid == null) return;
    const jid = untrack(() => job.id);
    api
      .jobCheckpointDetail(identity, jid, cid)
      .then((d) => {
        if (selectedCp === cid) cpDetail = d;
      })
      .catch(() => {
        if (selectedCp === cid) cpDetailErr = true;
      });
  });
  function toggleCp(id: number) {
    selectedCp = selectedCp === id ? null : id;
  }
  const vName = (vid: string) => job.vertices.find((v) => v.id === vid)?.name ?? vid;
  const modeLabel = (m: string) => (m === "exactly_once" ? "exactly once" : m === "at_least_once" ? "at least once" : m);
</script>

<div class="metrics">
  <MetricStrip>
    <Readout label="Interval" value={job.checkpoint.intervalMs === 0 ? "off" : duration(job.checkpoint.intervalMs)} sub="configured" />
    <Readout label="Completed" value={String(checkpoints?.counts.completed ?? 0)} sub="since start" />
    <Readout label="Failed" value={String(checkpoints?.counts.failed ?? 0)} sub="since start" />
    <Readout label="Restored" value={String(checkpoints?.counts.restored ?? 0)} sub="on recovery" />
  </MetricStrip>
</div>

{#if cpConfig}
  <div class="cp-config">
    <span><span class="k">Mode</span>{modeLabel(cpConfig.mode)}</span>
    <span><span class="k">Timeout</span>{cpConfig.timeoutMs ? duration(cpConfig.timeoutMs) : "—"}</span>
    <span><span class="k">Min pause</span>{duration(cpConfig.minPauseMs)}</span>
    <span><span class="k">Max concurrent</span>{cpConfig.maxConcurrent}</span>
    <span><span class="k">Unaligned</span>{cpConfig.unaligned ? "on" : "off"}</span>
    <span
      ><span class="k">Retention</span>{cpConfig.externalized
        ? cpConfig.deleteOnCancel
          ? "delete on cancel"
          : "retain on cancel"
        : "none"}</span
    >
    <span><span class="k">Tolerable failures</span>{cpConfig.tolerableFailed}</span>
    {#if cpConfig.stateBackend}<span><span class="k">Backend</span>{cpConfig.stateBackend}</span>{/if}
    {#if cpConfig.storage}<span><span class="k">Storage</span>{cpConfig.storage}</span>{/if}
  </div>
{/if}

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
      {#each [...(checkpoints?.history ?? [])].sort((a, b) => b.triggerTimestamp - a.triggerTimestamp) as c (c.id)}
        <tr class="cp-row" class:open={selectedCp === c.id} onclick={() => toggleCp(c.id)}>
          <td class="l num"
            >{c.id}{#if c.isSavepoint}<span class="sp-tag">savepoint</span>{/if}</td
          >
          <td>
            {#if c.status === "COMPLETED"}<span class="ok-tag">Completed</span>
            {:else if c.status === "IN_PROGRESS"}<span class="prog-tag">In progress</span>
            {:else}<span class="fail-tag">{c.status.charAt(0) + c.status.slice(1).toLowerCase()}</span>{/if}
          </td>
          <td class="r num">{ago(c.triggerTimestamp, now)}</td>
          <td class="r num">{c.durationMs ? (c.durationMs / 1000).toFixed(1) + " s" : "—"}</td>
          <td class="r num">{c.stateSize ? bytes(c.stateSize) : "—"}</td>
        </tr>
        {#if selectedCp === c.id}
          <tr class="cp-expand">
            <td colspan="5" class="cp-cell">
              {#if cpDetailErr}
                <div class="cp-inset cp-empty">Checkpoint detail is no longer available (Flink keeps only recent ones).</div>
              {:else if !cpDetail}
                <div class="cp-inset cp-empty">Loading breakdown…</div>
              {:else}
                <div class="cp-inset">
                  <div class="cp-stats">
                    <span><b class="num">{bytes(cpDetail.checkpointedSize)}</b> checkpointed</span>
                    <span><b class="num">{bytes(cpDetail.stateSize)}</b> full state</span>
                    <span><b class="num">{(cpDetail.durationMs / 1000).toFixed(1)} s</b> end-to-end</span>
                    <span><b class="num">{bytes(cpDetail.alignmentBuffered)}</b> alignment</span>
                    <span><b class="num">{cpDetail.ackSubtasks} / {cpDetail.numSubtasks}</b> acked</span>
                    {#if cpDetail.checkpointType}<span class="cp-type">{cpDetail.checkpointType.toLowerCase().replace(/_/g, " ")}</span
                      >{/if}
                  </div>
                  {#if cpDetail.externalPath}<div class="cp-path">
                      <span class="k">Path</span><code title={cpDetail.externalPath}>{cpDetail.externalPath}</code>
                    </div>{/if}
                  {#if cpDetail.tasks.length > 1}
                    <div class="op-grid">
                      <span class="op-h l">Operator</span><span class="op-h">Acked</span><span class="op-h">State</span>
                      <span class="op-h">Checkpointed</span><span class="op-h">Duration</span><span class="op-h">Alignment</span>
                      {#each cpDetail.tasks as t (t.vertexId)}
                        <span class="op-c name" title={vName(t.vertexId)}>{vName(t.vertexId)}</span>
                        <span class="op-c num">{t.ackSubtasks} / {t.numSubtasks}</span>
                        <span class="op-c num">{bytes(t.stateSize)}</span>
                        <span class="op-c num">{bytes(t.checkpointedSize)}</span>
                        <span class="op-c num">{(t.durationMs / 1000).toFixed(1)} s</span>
                        <span class="op-c num">{bytes(t.alignmentBuffered)}</span>
                      {/each}
                    </div>
                  {/if}
                </div>
              {/if}
            </td>
          </tr>
        {/if}
      {/each}
    </tbody>
  </Table>
</div>

<style>
  .metrics {
    margin-bottom: 16px;
  }
  .cp-config {
    display: flex;
    flex-wrap: wrap;
    gap: 8px 22px;
    margin-bottom: 24px;
    font-size: 12px;
    color: var(--ink-2);
  }
  .cp-config .k,
  .cp-path .k {
    margin-right: 7px;
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.04em;
    text-transform: uppercase;
    color: var(--ink-3);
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
  .pane :global(.cp-row) {
    cursor: pointer;
  }
  .pane :global(.cp-row.open) {
    background: var(--accent-soft);
    box-shadow: inset 3px 0 0 var(--accent);
  }

  /* Inline expansion row: kill the kit cell's padding so the inset fills it. */
  .pane :global(td.cp-cell) {
    padding: 0;
    background: var(--sunken);
  }
  .cp-inset {
    padding: 14px 16px;
  }
  .cp-inset.cp-empty {
    color: var(--ink-3);
    font-size: 12.5px;
  }
  .cp-stats {
    display: flex;
    flex-wrap: wrap;
    gap: 18px;
    align-items: center;
    margin-bottom: 12px;
    font-size: 12px;
    color: var(--ink-3);
  }
  .cp-stats b {
    color: var(--ink);
    font-weight: 600;
  }
  /* Pushed to the far right of the stats row so it reads as a label, not a stray chip mid-line. */
  .cp-type {
    margin-left: auto;
    font-family: var(--mono);
    font-size: 9.5px;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: var(--ink-3);
    border: 1px solid var(--line);
    padding: 2px 7px;
    border-radius: 999px;
  }
  /* A quiet labelled line, not a boxed input — the path is reference info, not a control. */
  .cp-path {
    display: flex;
    align-items: baseline;
    gap: 4px;
    min-width: 0;
    margin-bottom: 14px;
  }
  .cp-path code {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-family: var(--mono);
    font-size: 11px;
    color: var(--ink-2);
  }
  /* Per-operator breakdown as a borderless grid that sits flush on the inset (only shown for ≥2
     operators; a single operator's numbers are already the job-wide stats above). */
  .op-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto auto auto auto auto;
    border-top: 1px solid var(--line);
    font-size: 12px;
  }
  .op-h,
  .op-c {
    padding: 7px 12px;
    text-align: right;
    border-bottom: 1px solid var(--line);
  }
  /* Operator column left-aligned; outer edges flush with the rest of the inset content. */
  .op-h.l,
  .op-c.name {
    text-align: left;
    padding-left: 0;
  }
  .op-grid > :nth-child(6n) {
    padding-right: 0;
  }
  .op-h {
    font-family: var(--mono);
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: var(--ink-3);
  }
  .op-c {
    color: var(--ink-2);
  }
  .op-c.name {
    color: var(--ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  /* Drop the bottom border on the last row (6 cells = one row). */
  .op-grid > :nth-last-child(-n + 6) {
    border-bottom: none;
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
