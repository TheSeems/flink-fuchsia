<script lang="ts">
  // Configuration tab: the job's execution config + user-provided settings. Loads its own data.
  import type { Identity, JobDetail } from "../../lib/types";
  import { api } from "../../lib/api";
  import { polled } from "../../lib/resource.svelte";
  import Table from "../../lib/ui/Table.svelte";

  let { job, identity }: { job: JobDetail; identity: Identity } = $props();

  const cfgRes = polled(() => api.jobConfig(identity, job.id));
  const cfg = $derived(cfgRes.current);
</script>

<div class="pane">
  <Table>
    <thead><tr><th class="l">Key</th><th class="l">Value</th></tr></thead>
    <tbody>
      {#if !cfg}
        <tr><td colspan="2" class="empty-row">Loading configuration…</td></tr>
      {/if}
      {#each cfg ?? [] as c}
        <tr><td class="l num key">{c.key}</td><td class="l num val">{c.value}</td></tr>
      {/each}
    </tbody>
  </Table>
</div>

<style>
  /* Slotted cells live inside <Table>; scope under .pane so these beat the kit's :global(td). */
  .pane :global(td.key) {
    color: var(--ink);
  }
  .pane :global(td.val) {
    color: var(--ink-2);
  }
  .pane :global(.empty-row) {
    text-align: center;
    color: var(--ink-3);
    padding: 28px;
    font-size: 13px;
  }
</style>
