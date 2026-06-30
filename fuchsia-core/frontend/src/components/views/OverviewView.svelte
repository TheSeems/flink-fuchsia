<script lang="ts">
  import type { ClusterOverview, JobSummary } from "../../lib/types";
  import { duration } from "../../lib/format";
  import Readout from "../common/Readout.svelte";
  import StatusPill from "../common/StatusPill.svelte";
  import TaskBadge from "../common/TaskBadge.svelte";
  import Table from "../../lib/ui/Table.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";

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

  <MetricStrip>
    <Readout label="Task Managers" value={String(overview.taskManagers)} sub="registered" />
    <Readout label="Slots" value="{overview.slotsAvailable} / {overview.slotsTotal}" sub="free of total" />
    <Readout label="Running" value={String(overview.jobsRunning)} sub="jobs" />
    <Readout label="Finished" value={String(overview.jobsFinished)} sub="jobs" />
    <Readout label="Failed" value={String(overview.jobsFailed)} sub="jobs" tone={overview.jobsFailed > 0 ? "var(--danger)" : ""} />
  </MetricStrip>

  <div class="section-h"><span class="eyebrow">Jobs</span></div>
  <Table>
    <thead>
      <tr><th class="l">Name</th><th>Status</th><th class="l">Subtasks</th><th>Parallelism</th><th>Uptime</th></tr>
    </thead>
    <tbody>
      {#snippet jobRow(job: JobSummary)}
        <tr onclick={() => onopen(job.id)}>
          <td class="l name" title={job.name}>{job.name}</td>
          <td><StatusPill status={job.status} /></td>
          <td class="l"><TaskBadge tasks={job.tasks} /></td>
          <td class="num">{job.parallelism}</td>
          <td class="num">{duration(job.durationMs)}</td>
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
  .section-h {
    margin: 28px 0 12px;
  }
  /* Name column absorbs the slack so the numeric columns pack to the right without gaps. */
  :global(.page th:first-child),
  :global(.page td:first-child) {
    width: 100%;
  }
  :global(.page tbody tr) {
    cursor: pointer;
  }
  :global(.page td.name) {
    color: var(--ink);
    font-weight: 500;
  }
  :global(.page .sep-row),
  :global(.page .sep-row:hover td) {
    cursor: default;
    background: transparent;
  }
  :global(.page .sep-row td) {
    padding: 13px 16px 6px;
    font-family: var(--mono);
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.07em;
    text-transform: uppercase;
    color: var(--ink-3);
    text-align: left;
  }
  :global(.page td.empty) {
    text-align: center;
    color: var(--ink-3);
    padding: 22px;
  }
</style>
