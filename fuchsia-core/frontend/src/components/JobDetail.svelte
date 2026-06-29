<script lang="ts">
  import type { CheckpointsInfo, ConfigEntry, ExceptionsInfo, Identity, JobDetail, Permission, SubtaskInfo, Vertex } from "../lib/types";
  import { can, denyReason } from "../lib/auth";
  import { api } from "../lib/api";
  import { nav } from "../lib/route.svelte";
  import { bytes, compact, duration, ago } from "../lib/format";
  import Dag from "./Dag.svelte";
  import Readout from "./Readout.svelte";
  import Sparkline from "./Sparkline.svelte";
  import StatusPill from "./StatusPill.svelte";
  import TaskBadge from "./TaskBadge.svelte";

  let {
    job,
    identity,
    now,
    onaction,
  }: {
    job: JobDetail;
    identity: Identity;
    now: number;
    onaction: (message: string, ok: boolean) => void;
  } = $props();

  type Tab = "overview" | "checkpoints" | "exceptions" | "configuration";
  const TAB_IDS: Tab[] = ["overview", "checkpoints", "exceptions", "configuration"];
  // The active tab lives in the shared route store, so it's part of the shareable URL.
  const tab = $derived<Tab>(TAB_IDS.includes(nav.tab as Tab) ? (nav.tab as Tab) : "overview");
  function setTab(t: Tab) {
    nav.tab = t;
  }

  // The vertex selected from the graph or operators list. Its metrics + per-subtask breakdown show in
  // one place: the inspector panel below the graph.
  let expanded = $state<string | null>(null);
  let subtasks = $state<Record<string, SubtaskInfo[]>>({});
  const selectedVertex = $derived(expanded ? job.vertices.find((v) => v.id === expanded) ?? null : null);
  function select(id: string | null) {
    expanded = id;
    // Bring the inspector into view (no-op if it's already on screen).
    if (id) requestAnimationFrame(() => document.getElementById("vertex-inspector")?.scrollIntoView({ behavior: "smooth", block: "nearest" }));
  }
  function toggleVertex(v: Vertex) {
    select(expanded === v.id ? null : v.id);
  }
  function selectVertex(id: string) {
    select(id);
  }
  $effect(() => {
    const j = job;
    const ex = expanded;
    if (!ex) return;
    api.vertexSubtasks(identity, j.id, ex).then((s) => (subtasks = { ...subtasks, [ex]: s })).catch(() => {});
  });
  const tabs: { id: Tab; label: string }[] = [
    { id: "overview", label: "Overview" },
    { id: "checkpoints", label: "Checkpoints" },
    { id: "exceptions", label: "Exceptions" },
    { id: "configuration", label: "Configuration" },
  ];

  // Collapse the open operator row only when a different job is opened. Guarding on the id value (not
  // the job object) stops each poll's fresh-but-same-id object from collapsing it. The tab persists
  // across jobs by design (it's in the URL).
  let lastId = $state(job.id);
  $effect(() => {
    if (job.id !== lastId) {
      lastId = job.id;
      expanded = null;
    }
  });

  type Action = { label: string; perm: Permission; danger?: boolean };
  const actions: Action[] = [
    { label: "Savepoint", perm: "savepoint" },
    { label: "Cancel", perm: "cancel", danger: true },
  ];

  async function run(a: Action) {
    if (!can(identity, a.perm)) {
      onaction(denyReason(a.perm), false);
      return;
    }
    const params: Record<string, string> = {};
    if (a.label === "Rescale") {
      const p = window.prompt(`New parallelism for ${job.name}?`, String(job.parallelism));
      if (!p) return;
      params.parallelism = p;
    }
    const res = await api.action(identity, job.id, a.label.toLowerCase(), params);
    onaction(res.message || (res.ok ? `${a.label} requested` : `${a.label} failed`), res.ok);
  }

  // Real tab data, loaded (and live-refreshed) only while the relevant tab is open.
  let exceptions = $state<ExceptionsInfo | null>(null);
  let checkpoints = $state<CheckpointsInfo | null>(null);
  let jobCfg = $state<ConfigEntry[] | null>(null);
  $effect(() => {
    const j = job; // re-run on poll
    const t = tab;
    if (t === "checkpoints") api.jobCheckpoints(identity, j.id).then((c) => (checkpoints = c)).catch(() => {});
    else if (t === "exceptions") api.jobExceptions(identity, j.id).then((e) => (exceptions = e)).catch(() => {});
    else if (t === "configuration") api.jobConfig(identity, j.id).then((c) => (jobCfg = c)).catch(() => {});
  });
  // Sorted oldest→newest for the trend sparklines.
  const cpHistory = $derived(checkpoints ? [...checkpoints.history].sort((a, b) => a.triggerTimestamp - b.triggerTimestamp) : []);

  let copied = $state(false);
  function copyId() {
    navigator.clipboard?.writeText(job.id).then(() => {
      copied = true;
      setTimeout(() => (copied = false), 1200);
    });
  }
</script>

<div class="detail">
  <div class="head">
    <div class="hl">
      <div class="title-row">
        <h1 title={job.name}>{job.name}</h1>
        <StatusPill status={job.status} />
      </div>
      <div class="subline">
        <span class="fact">running <span class="num">{duration(job.durationMs)}</span></span>
        <button class="id num" onclick={copyId} title="Copy job id">{job.id}<span class="copy">{copied ? "copied" : "copy"}</span></button>
      </div>
    </div>

    {#if job.status === "RUNNING"}
      <div class="actions">
        {#each actions as a}
          {@const allowed = can(identity, a.perm)}
          <button
            class="act"
            class:danger={a.danger}
            class:locked={!allowed}
            disabled={!allowed}
            title={allowed ? a.label : denyReason(a.perm)}
            onclick={() => run(a)}
          >
            {a.label}
          </button>
        {/each}
      </div>
    {/if}
  </div>

  <div class="tabs">
    {#each tabs as t}
      <button class="tab" class:active={tab === t.id} onclick={() => setTab(t.id)}>{t.label}</button>
    {/each}
  </div>

  {#if tab === "overview"}
    <div class="strip">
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
    <Dag vertices={job.vertices} jobId={job.id} selected={expanded} onselect={selectVertex} />

    {#if selectedVertex}
      <div class="inspector" id="vertex-inspector">
        <div class="insp-head">
          <div class="insp-title">
            <span class="insp-name" title={selectedVertex.name}>{selectedVertex.name}</span>
            <StatusPill status={selectedVertex.status} />
          </div>
          <button class="insp-close" onclick={() => select(null)} title="Close" aria-label="Close inspector">
            <svg viewBox="0 0 14 14" width="13" height="13"><path d="M3 3l8 8M11 3l-8 8" stroke="currentColor" stroke-width="1.6" fill="none" stroke-linecap="round" /></svg>
          </button>
        </div>
        <div class="strip insp-strip">
          <Readout label="Parallelism" value={String(selectedVertex.parallelism)} sub="subtasks" />
          <Readout label="Records in" value={compact(selectedVertex.recordsInPerSec) + "/s"} sub="per second" />
          <Readout label="Records out" value={compact(selectedVertex.recordsOutPerSec) + "/s"} sub="per second" />
          <Readout
            label="Backpressure"
            value={Math.round(selectedVertex.backpressure * 100) + "%"}
            sub={`${Math.round(selectedVertex.busy * 100)}% busy`}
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
                {#each subtasks[selectedVertex.id] as s}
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
          {#each job.vertices as v}
            <tr class="op-row" id="op-{v.id}" class:open={expanded === v.id} onclick={() => toggleVertex(v)}>
              <td class="l name" title={v.name}>{v.name}</td>
              <td><StatusPill status={v.status} subtle /></td>
              <td class="l"><TaskBadge tasks={v.tasks} /></td>
              <td class="r num">{v.parallelism}</td>
              <td class="r num">{compact(v.recordsInPerSec)}/s</td>
              <td class="r num">{compact(v.recordsOutPerSec)}/s</td>
              <td class="r num" style="color: {v.backpressure >= 0.25 ? (v.backpressure >= 0.55 ? 'var(--danger)' : 'var(--warn)') : 'var(--ink-3)'}">
                {Math.round(v.backpressure * 100)}%
              </td>
              <td class="r num">{Math.round(v.busy * 100)}%</td>
            </tr>
          {/each}
        </tbody>
      </table>
    </div>
  {:else if tab === "checkpoints"}
    <div class="strip">
      <Readout label="Interval" value={job.checkpoint.intervalMs === 0 ? "off" : duration(job.checkpoint.intervalMs)} sub="configured" />
      <Readout label="Completed" value={String(checkpoints?.counts.completed ?? 0)} sub="since start" />
      <Readout label="Failed" value={String(checkpoints?.counts.failed ?? 0)} sub="since start" />
      <Readout label="Restored" value={String(checkpoints?.counts.restored ?? 0)} sub="on recovery" />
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

    <div class="table-wrap mt">
      <table>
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
      </table>
    </div>
  {:else if tab === "exceptions"}
    {#if !exceptions}
      <div class="empty-state">Loading exceptions…</div>
    {:else if !exceptions.rootException && exceptions.history.length === 0}
      <div class="empty-state">No exceptions reported for this job.</div>
    {:else}
      {#if exceptions.rootException}
        <div class="exc">
          <div class="exc-head">
            <span class="exc-title">Root exception</span>
            {#if exceptions.rootTimestamp}<span class="exc-when num">{ago(exceptions.rootTimestamp, now)}</span>{/if}
          </div>
          <pre class="trace num">{exceptions.rootException}</pre>
        </div>
      {/if}
      {#if exceptions.history.length > 0}
        <div class="exc-hist-head eyebrow">Exception history{exceptions.truncated ? " (truncated)" : ""}</div>
        {#each exceptions.history as e}
          <details class="exc-item">
            <summary>
              <span class="exc-name num">{e.name}</span>
              {#if e.taskName}<span class="exc-task">{e.taskName}</span>{/if}
              {#if e.timestamp}<span class="exc-when num">{ago(e.timestamp, now)}</span>{/if}
            </summary>
            <pre class="trace num">{e.stacktrace}</pre>
          </details>
        {/each}
      {/if}
    {/if}
  {:else}
    <div class="table-wrap">
      <table>
        <thead><tr><th class="l">Key</th><th class="l">Value</th></tr></thead>
        <tbody>
          {#if !jobCfg}
            <tr><td colspan="2" class="empty-row">Loading configuration…</td></tr>
          {/if}
          {#each jobCfg ?? [] as c}
            <tr><td class="l num key">{c.key}</td><td class="l num val">{c.value}</td></tr>
          {/each}
        </tbody>
      </table>
    </div>
  {/if}
</div>

<style>
  .detail {
    flex: 1;
    overflow-y: auto;
    padding: 24px 28px 44px;
    min-width: 0;
  }
  .head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 24px;
    flex-wrap: wrap;
  }
  .title-row {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
  }
  h1 {
    font-family: var(--display);
    font-size: 22px;
    margin: 0;
    font-weight: 600;
    letter-spacing: -0.015em;
    max-width: 60ch;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .subline {
    display: flex;
    align-items: center;
    gap: 18px;
    margin-top: 10px;
    font-size: 12px;
    color: var(--ink-2);
    flex-wrap: wrap;
  }
  .id {
    color: var(--ink-3);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 2px 6px;
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    background: transparent;
    cursor: pointer;
  }
  .id:hover {
    border-color: var(--line-strong);
    background: var(--panel);
    color: var(--ink-2);
  }
  .id .copy {
    font-size: 9.5px;
    text-transform: uppercase;
    letter-spacing: 0.06em;
    color: var(--accent);
    opacity: 0;
    transition: opacity 0.1s;
  }
  .id:hover .copy {
    opacity: 1;
  }
  .actions {
    display: flex;
    gap: 7px;
    flex-wrap: wrap;
  }
  .act {
    padding: 7px 14px;
    border-radius: var(--radius-sm);
    border: 1px solid var(--line-strong);
    background: var(--panel);
    color: var(--ink);
    font-size: 12.5px;
    font-weight: 500;
    cursor: pointer;
    box-shadow: var(--shadow-card);
  }
  .act:hover:not(:disabled) {
    background: var(--sunken);
  }
  .act.danger:hover:not(:disabled) {
    color: var(--danger);
    border-color: var(--danger);
    background: var(--danger-soft);
  }
  .act.locked {
    color: var(--ink-3);
    background: transparent;
    border-style: dashed;
    box-shadow: none;
    cursor: not-allowed;
  }

  .tabs {
    display: flex;
    gap: 2px;
    margin: 20px 0 22px;
    border-bottom: 1px solid var(--line);
  }
  .tab {
    padding: 9px 14px;
    border: none;
    background: transparent;
    color: var(--ink-2);
    font-size: 13px;
    font-weight: 500;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    margin-bottom: -1px;
  }
  .tab:hover {
    color: var(--ink);
  }
  .tab.active {
    color: var(--accent);
    border-bottom-color: var(--accent);
  }

  .strip {
    display: flex;
    align-items: stretch;
    margin: 0 0 26px;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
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
  .table-wrap.mt {
    margin-top: 16px;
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
  .strip.insp-strip {
    margin: 0;
    border: none;
    border-bottom: 1px solid var(--line);
    border-radius: 0;
    box-shadow: none;
  }
  .insp-sub {
    overflow-x: auto;
  }
  td.key {
    color: var(--ink);
  }
  td.val {
    color: var(--ink-2);
  }
  .empty-row,
  .empty-state {
    text-align: center;
    color: var(--ink-3);
    padding: 28px;
    font-size: 13px;
  }
  .empty-state {
    background: var(--panel);
    border: 1px dashed var(--line-strong);
    border-radius: var(--radius);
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

  .exc {
    background: var(--panel);
    border: 1px solid var(--line);
    border-left: 3px solid var(--danger);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  .exc-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 16px;
    border-bottom: 1px solid var(--line);
  }
  .exc-title {
    font-weight: 600;
    font-size: 13px;
    color: var(--danger);
  }
  .exc-when {
    font-size: 11px;
    color: var(--ink-3);
  }
  .trace {
    margin: 0;
    padding: 16px;
    font-size: 12px;
    line-height: 1.7;
    color: var(--ink-2);
    white-space: pre-wrap;
    word-break: break-word;
    overflow-x: auto;
  }

  .exc-hist-head {
    margin: 24px 0 10px;
  }
  .exc-item {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    margin-bottom: 8px;
    overflow: hidden;
  }
  .exc-item summary {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 11px 16px;
    cursor: pointer;
    list-style: none;
    font-size: 12.5px;
  }
  .exc-item summary::-webkit-details-marker {
    display: none;
  }
  .exc-item[open] summary {
    border-bottom: 1px solid var(--line);
  }
  .exc-name {
    color: var(--danger);
    font-weight: 500;
  }
  .exc-task {
    color: var(--ink-2);
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
</style>
