<script lang="ts">
  // Overview tab: metric strip, dataflow graph, per-operator table, and the inspector for a selected
  // operator. Owns the selection + subtask loading.
  import type { Identity, JobDetail, SubtaskInfo, Vertex } from "../../lib/types";
  import { can } from "../../lib/auth";
  import { api } from "../../lib/api";
  import { bytes, compact, duration, ago } from "../../lib/format";
  import Dag from "./Dag.svelte";
  import Readout from "../common/Readout.svelte";
  import StatusPill from "../common/StatusPill.svelte";
  import TaskBadge from "../common/TaskBadge.svelte";
  import Button from "../../lib/ui/Button.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";

  let {
    job,
    identity,
    now,
    canRescale,
    onRescale,
  }: {
    job: JobDetail;
    identity: Identity;
    now: number;
    canRescale: boolean;
    onRescale: (vertex?: Vertex | null) => void;
  } = $props();

  let expanded = $state<string | null>(null);
  let subtasks = $state<Record<string, SubtaskInfo[]>>({});
  const selectedVertex = $derived(expanded ? (job.vertices.find((v) => v.id === expanded) ?? null) : null);
  function select(id: string | null) {
    expanded = id;
    // Bring the inspector into view (no-op if it's already on screen).
    if (id)
      requestAnimationFrame(() => document.getElementById("vertex-inspector")?.scrollIntoView({ behavior: "smooth", block: "nearest" }));
  }
  function toggleVertex(v: Vertex) {
    select(expanded === v.id ? null : v.id);
  }
  $effect(() => {
    const j = job;
    const ex = expanded;
    if (!ex) return;
    api
      .vertexSubtasks(identity, j.id, ex)
      .then((s) => (subtasks = { ...subtasks, [ex]: s }))
      .catch(() => {});
  });

  // Current event-time watermark of the selected operator (min across its subtasks). Refreshes on poll
  // for liveness; cleared only when a different operator is opened, so it doesn't blank each tick.
  let watermark = $state<number | null>(null);
  let wmFor = "";
  $effect(() => {
    const j = job; // poll dependency for liveness
    const ex = expanded;
    if (!ex) {
      watermark = null;
      wmFor = "";
      return;
    }
    if (ex !== wmFor) {
      watermark = null;
      wmFor = ex;
    }
    api
      .vertexWatermark(identity, j.id, ex)
      .then((w) => {
        if (expanded === ex) watermark = w;
      })
      .catch(() => {});
  });
  // Collapse the open operator row when a different job is opened (guard on the id, not the poll object).
  let lastId = $state("");
  $effect(() => {
    if (job.id !== lastId) {
      lastId = job.id;
      expanded = null;
    }
  });
</script>

<div class="metrics">
  <MetricStrip>
    <Readout label="Throughput" value={compact(job.recordsPerSec) + "/s"} sub="records per second" />
    <Readout label="Parallelism" value={String(job.parallelism)} sub="{job.vertices.length} operators" />
    <Readout
      label="Last checkpoint"
      value={job.checkpoint.lastCompletedMs ? ago(job.checkpoint.lastCompletedMs, now) : "none"}
      sub={job.checkpoint.intervalMs === 0
        ? "checkpointing off"
        : job.checkpoint.inProgress
          ? "in progress"
          : `every ${duration(job.checkpoint.intervalMs)}`}
    />
    <Readout label="State size" value={bytes(job.checkpoint.sizeBytes)} sub="last checkpoint" />
  </MetricStrip>
</div>

<div class="section-h">
  <span class="eyebrow">Dataflow</span>
  <span class="legend">
    <i style="background: #52c41a"></i>running
    <i style="background: #f5222d"></i>busy
    <i style="background: #6f6f6f"></i>backpressured
    <i class="flow"></i>throughput
  </span>
</div>
<Dag vertices={job.vertices} jobId={job.id} selected={expanded} onselect={(id) => select(id)} />

{#if selectedVertex}
  <div class="inspector" id="vertex-inspector">
    <div class="insp-head">
      <div class="insp-title">
        <span class="insp-name" title={selectedVertex.name}>{selectedVertex.name}</span>
        <StatusPill status={selectedVertex.status} />
      </div>
      <div class="insp-actions">
        {#if can(identity, "rescale") && canRescale}
          <Button size="sm" onclick={() => onRescale(selectedVertex)} title="Rescale this operator">
            <svg viewBox="0 0 16 16" width="13" height="13"
              ><path
                d="M2 6V2h4M14 10v4h-4M2.5 2.5 7 7M13.5 13.5 9 9"
                fill="none"
                stroke="currentColor"
                stroke-width="1.4"
                stroke-linecap="round"
                stroke-linejoin="round"
              /></svg
            >
            Rescale
          </Button>
        {/if}
        <button class="insp-close" onclick={() => select(null)} title="Close" aria-label="Close inspector">
          <svg viewBox="0 0 14 14" width="13" height="13"
            ><path d="M3 3l8 8M11 3l-8 8" stroke="currentColor" stroke-width="1.6" fill="none" stroke-linecap="round" /></svg
          >
        </button>
      </div>
    </div>
    <div class="insp-strip">
      <Readout label="Parallelism" value={String(selectedVertex.parallelism)} sub="subtasks" />
      <Readout label="Records in" value={compact(selectedVertex.recordsInPerSec) + "/s"} sub="per second" />
      <Readout label="Records out" value={compact(selectedVertex.recordsOutPerSec) + "/s"} sub="per second" />
      <Readout
        label="Backpressure"
        value={Math.round(selectedVertex.backpressure * 100) + "%"}
        sub={`${Math.round(selectedVertex.busy * 100)}% busy`}
      />
      <Readout
        label="Watermark"
        value={watermark != null ? ago(watermark, now) : "none"}
        sub={watermark != null ? "behind now" : "no event time"}
      />
    </div>
    <div class="insp-sub">
      {#if subtasks[selectedVertex.id]}
        <table class="subtable">
          <thead>
            <tr>
              <th class="l">Subtask</th><th>Status</th><th class="l">Host</th>
              <th class="r">Records in</th><th class="r">Records out</th>
              <th class="r">Data in</th><th class="r">Data out</th>
            </tr>
          </thead>
          <tbody>
            {#each subtasks[selectedVertex.id] as s (s.index)}
              <tr>
                <td class="l num">#{s.index}</td>
                <td><StatusPill status={s.status} subtle /></td>
                <td class="l num">{s.host}</td>
                <td class="r num">{compact(s.recordsIn)}</td>
                <td class="r num">{compact(s.recordsOut)}</td>
                <td class="r num">{bytes(s.bytesIn)}</td>
                <td class="r num">{bytes(s.bytesOut)}</td>
              </tr>
            {/each}
          </tbody>
        </table>
      {:else}
        <div class="sub-loading">Loading subtasks…</div>
      {/if}
    </div>
  </div>
{/if}

<div class="section-h mt">
  <span class="eyebrow">Operators</span>
</div>
<div class="table-wrap">
  <table>
    <thead>
      <tr>
        <th class="l">Operator</th>
        <th>Status</th>
        <th class="l">Subtasks</th>
        <th class="r">Parallelism</th>
        <th class="r">Records in</th>
        <th class="r">Records out</th>
        <th class="r">Backpressure</th>
        <th class="r">Busy</th>
      </tr>
    </thead>
    <tbody>
      {#each job.vertices as v (v.id)}
        <tr class="op-row" id="op-{v.id}" class:open={expanded === v.id} onclick={() => toggleVertex(v)}>
          <td class="l name" title={v.name}>{v.name}</td>
          <td><StatusPill status={v.status} subtle /></td>
          <td class="l"><TaskBadge tasks={v.tasks} /></td>
          <td class="r num">{v.parallelism}</td>
          <td class="r num">{compact(v.recordsInPerSec)}/s</td>
          <td class="r num">{compact(v.recordsOutPerSec)}/s</td>
          <td
            class="r num"
            style="color: {v.backpressure >= 0.25 ? (v.backpressure >= 0.55 ? 'var(--danger)' : 'var(--warn)') : 'var(--ink-3)'}"
          >
            {Math.round(v.backpressure * 100)}%
          </td>
          <td class="r num">{Math.round(v.busy * 100)}%</td>
        </tr>
      {/each}
    </tbody>
  </table>
</div>

<style>
  .metrics {
    margin-bottom: 26px;
  }
  .section-h {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
  .section-h.mt {
    margin-top: 26px;
  }
  .legend {
    display: flex;
    align-items: center;
    gap: 5px;
    font-size: 11px;
    color: var(--ink-3);
  }
  .legend i {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    display: inline-block;
    margin-left: 13px;
  }
  .legend i:first-child {
    margin-left: 0;
  }
  /* Throughput swatch: a dotted line echoing the animated (green) flow dots between operators. */
  .legend i.flow {
    width: 16px;
    height: 0;
    border-radius: 0;
    border-top: 2px dotted #52c41a;
  }

  .table-wrap {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow-x: auto;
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
  th.l,
  td.l {
    text-align: left;
  }
  th.r,
  td.r {
    text-align: right;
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
  td.name {
    color: var(--ink);
    font-weight: 500;
    max-width: 360px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .op-row {
    cursor: pointer;
  }
  .op-row.open {
    background: var(--accent-soft);
    box-shadow: inset 3px 0 0 var(--accent);
  }
  .subtable {
    width: 100%;
    border-collapse: collapse;
    font-size: 12px;
  }
  .subtable th {
    background: transparent;
    border-bottom: 1px solid var(--line);
    padding: 8px 16px 8px 28px;
    color: var(--ink-3);
  }
  .subtable td {
    padding: 8px 16px 8px 28px;
    color: var(--ink-2);
    border-bottom: 1px solid var(--line);
  }
  .subtable tbody tr:last-child td {
    border-bottom: none;
  }
  .subtable tbody tr:hover {
    background: var(--sunken);
  }
  .sub-loading {
    padding: 14px 28px;
    color: var(--ink-3);
    font-size: 12px;
  }

  /* Vertex inspector — the single detail surface for a node clicked in the graph (or a row). */
  .inspector {
    margin-top: 16px;
    background: var(--panel);
    border: 1px solid var(--accent-line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  .insp-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 12px 16px;
    background: var(--sunken);
    border-bottom: 1px solid var(--line);
  }
  .insp-title {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
  }
  .insp-name {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .insp-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
  .insp-close {
    display: grid;
    place-items: center;
    width: 26px;
    height: 26px;
    border: none;
    background: transparent;
    color: var(--ink-3);
    border-radius: 6px;
    cursor: pointer;
    flex-shrink: 0;
  }
  .insp-close:hover {
    background: var(--panel);
    color: var(--ink);
  }
  .insp-strip {
    display: flex;
    align-items: stretch;
    border-bottom: 1px solid var(--line);
  }
  .insp-strip > :global(.cell + .cell) {
    border-left: 1px solid var(--line);
  }
  .insp-sub {
    overflow-x: auto;
  }
</style>
