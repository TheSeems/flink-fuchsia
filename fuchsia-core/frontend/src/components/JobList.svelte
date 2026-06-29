<script lang="ts">
  import type { JobSummary } from "../lib/types";
  import { duration } from "../lib/format";
  import { statusColor } from "../lib/status";
  import StatusPill from "./StatusPill.svelte";
  import TaskBadge from "./TaskBadge.svelte";

  let {
    jobs,
    selectedId,
    onselect,
    oncollapse,
  }: {
    jobs: JobSummary[];
    selectedId: string | null;
    onselect: (id: string) => void;
    oncollapse: () => void;
  } = $props();

  // Running (and still-active) jobs on top; completed (terminal) jobs sink to the bottom.
  const TERMINAL = new Set(["FINISHED", "FAILED", "CANCELED"]);
  const running = $derived(jobs.filter((j) => !TERMINAL.has(j.status)));
  const completed = $derived(jobs.filter((j) => TERMINAL.has(j.status)));
</script>

<aside class="list">
  <div class="head">
    <span class="eyebrow">Jobs</span>
    <span class="count num">{jobs.length}</span>
    <span class="flex"></span>
    <button class="collapse" onclick={oncollapse} title="Hide jobs list" aria-label="Hide jobs list">
      <svg viewBox="0 0 16 16" width="14" height="14"><rect x="1.5" y="2" width="5" height="12" rx="1.2" fill="none" stroke="currentColor" stroke-width="1.3" /><rect x="8.5" y="2" width="6" height="12" rx="1.2" /></svg>
    </button>
  </div>

  {#if jobs.length === 0}
    <div class="empty">No jobs.</div>
  {/if}

  {#snippet jobRow(job: JobSummary)}
    <button class="row" class:sel={job.id === selectedId} onclick={() => onselect(job.id)}>
      <span class="tick" style="background: {statusColor(job.status)}"></span>
      <span class="info">
        <span class="r1">
          <span class="jname" title={job.name}>{job.name}</span>
          <span class="bw"><TaskBadge tasks={job.tasks} /></span>
          <span class="st"><StatusPill status={job.status} subtle /></span>
        </span>
        <span class="line2">
          <span class="dur num">{duration(job.durationMs)}</span>
        </span>
      </span>
    </button>
  {/snippet}

  {#each running as job (job.id)}{@render jobRow(job)}{/each}

  {#if completed.length > 0}
    {#if running.length > 0}<div class="group-sep"><span>Completed</span></div>{/if}
    {#each completed as job (job.id)}{@render jobRow(job)}{/each}
  {/if}
</aside>

<style>
  .list {
    flex: 1;
    min-width: 0;
    border-right: 1px solid var(--line);
    background: var(--panel);
    padding: 12px 10px;
    overflow-y: auto;
  }
  .head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 6px 12px 10px;
  }
  .count {
    font-size: 11px;
    color: var(--ink-3);
  }
  .flex {
    flex: 1;
  }
  .collapse {
    display: grid;
    place-items: center;
    width: 26px;
    height: 26px;
    border: none;
    background: transparent;
    border-radius: var(--radius-sm);
    color: var(--ink-3);
    cursor: pointer;
  }
  .collapse:hover {
    background: var(--sunken);
    color: var(--ink);
  }
  .collapse svg {
    fill: currentColor;
  }
  .empty {
    padding: 16px 12px;
    color: var(--ink-3);
    font-size: 13px;
  }
  .group-sep {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 12px 6px 6px;
    font-family: var(--mono);
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.07em;
    text-transform: uppercase;
    color: var(--ink-3);
  }
  .group-sep::after {
    content: "";
    flex: 1;
    height: 1px;
    background: var(--line);
  }
  .row {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 11px;
    text-align: left;
    background: transparent;
    border: none;
    border-radius: var(--radius-sm);
    padding: 9px 11px 9px 0;
    margin-bottom: 1px;
    cursor: pointer;
    position: relative;
  }
  .row:hover {
    background: var(--sunken);
  }
  .row.sel {
    background: var(--accent-soft);
  }
  .tick {
    width: 3px;
    align-self: stretch;
    border-radius: 0 2px 2px 0;
    margin-right: 2px;
  }
  .info {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
    flex: 1;
  }
  .r1 {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .jname {
    flex: 0 1 auto;
    min-width: 0;
    font-size: 13px;
    font-weight: 500;
    color: var(--ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .bw {
    flex-shrink: 0;
    display: inline-flex;
  }
  .st {
    margin-left: auto;
    flex-shrink: 0;
  }
  .line2 {
    display: flex;
    align-items: center;
    font-size: 11px;
  }
  .dur {
    color: var(--ink-3);
  }
  .right {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 2px;
    flex-shrink: 0;
  }
  .rps {
    font-size: 11px;
    color: var(--ink-2);
  }
</style>
