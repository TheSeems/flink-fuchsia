<script lang="ts">
  import type { ClusterOverview, JobSummary } from "../lib/types";
  import { duration } from "../lib/format";
  import Readout from "./Readout.svelte";
  import StatusPill from "./StatusPill.svelte";
  import TaskBadge from "./TaskBadge.svelte";

  let {
    overview,
    jobs,
    onopen,
  }: {
    overview: ClusterOverview;
    jobs: JobSummary[];
    onopen: (id: string) => void;
  } = $props();

  const TERMINAL = new Set(["FINISHED", "FAILED", "CANCELED"]);
  const running = $derived(jobs.filter((j) => !TERMINAL.has(j.status)));
  const completed = $derived(jobs.filter((j) => TERMINAL.has(j.status)));
</script>

<div class="page">
  <h2>Cluster overview</h2>

  <div class="strip">
    <Readout label="Task Managers" value={String(overview.taskManagers)} sub="registered" />
    <Readout label="Slots" value="{overview.slotsAvailable} / {overview.slotsTotal}" sub="free of total" />
    <Readout label="Running" value={String(overview.jobsRunning)} sub="jobs" />
    <Readout label="Finished" value={String(overview.jobsFinished)} sub="jobs" />
    <Readout label="Failed" value={String(overview.jobsFailed)} sub="jobs" tone={overview.jobsFailed > 0 ? "var(--danger)" : ""} />
  </div>

  <div class="section-h"><span class="eyebrow">Jobs</span></div>
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th class="l">Name</th><th>Status</th><th class="l">Subtasks</th><th class="r">Parallelism</th><th class="r">Uptime</th></tr>
      </thead>
      <tbody>
        {#snippet jobRow(job: JobSummary)}
          <tr onclick={() => onopen(job.id)}>
            <td class="l name" title={job.name}>{job.name}</td>
            <td><StatusPill status={job.status} /></td>
            <td class="l"><TaskBadge tasks={job.tasks} /></td>
            <td class="r num">{job.parallelism}</td>
            <td class="r num">{duration(job.durationMs)}</td>
          </tr>
        {/snippet}

        {#if jobs.length === 0}
          <tr><td colspan="5" class="empty">No jobs.</td></tr>
        {/if}
        {#each running as job (job.id)}{@render jobRow(job)}{/each}
        {#if completed.length > 0}
          {#if running.length > 0}<tr class="sep-row"><td colspan="5">Completed</td></tr>{/if}
          {#each completed as job (job.id)}{@render jobRow(job)}{/each}
        {/if}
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
  }
  .strip > :global(.cell + .cell) {
    border-left: 1px solid var(--line);
  }
  .section-h {
    margin: 28px 0 12px;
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
  /* Name column absorbs the slack so the numeric columns pack to the right without gaps. */
  th:first-child,
  td:first-child {
    width: 100%;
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
  tbody tr:last-child td {
    border-bottom: none;
  }
  tbody tr {
    cursor: pointer;
  }
  tbody tr:hover {
    background: var(--sunken);
  }
  td.name {
    color: var(--ink);
    font-weight: 500;
  }
  .sep-row,
  .sep-row:hover td {
    cursor: default;
    background: transparent;
  }
  .sep-row td {
    padding: 13px 16px 6px;
    font-family: var(--mono);
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.07em;
    text-transform: uppercase;
    color: var(--ink-3);
    text-align: left;
  }
  td.empty {
    text-align: center;
    color: var(--ink-3);
    padding: 22px;
  }
</style>
