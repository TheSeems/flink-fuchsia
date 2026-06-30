<script lang="ts">
  // Exceptions tab: the root exception + collapsible exception history. Loads its own data while shown.
  import type { Identity, JobDetail } from "../../lib/types";
  import { api } from "../../lib/api";
  import { polled } from "../../lib/resource.svelte";
  import { ago } from "../../lib/format";
  import Empty from "../../lib/ui/Empty.svelte";

  let { job, identity, now }: { job: JobDetail; identity: Identity; now: number } = $props();

  const exRes = polled(() => api.jobExceptions(identity, job.id));
  const exceptions = $derived(exRes.current);
</script>

{#if !exceptions}
  <Empty>Loading exceptions…</Empty>
{:else if !exceptions.rootException && exceptions.history.length === 0}
  <Empty>No exceptions reported for this job.</Empty>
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

<style>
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
