<script lang="ts">
  import { STATUS_COLORS, TASK_STATUS_ORDER } from "../../lib/status";

  let { tasks }: { tasks: Record<string, number> } = $props();

  // Normalize case: /jobs/overview counts are lowercase ({running:66}) but /jobs/:id vertices are UPPERCASE.
  const counts = $derived(Object.fromEntries(Object.entries(tasks ?? {}).map(([k, v]) => [k.toUpperCase(), Number(v) || 0])));
  const segments = $derived(TASK_STATUS_ORDER.filter((s) => (counts[s] ?? 0) > 0).map((s) => ({ status: s, count: counts[s] })));
</script>

<span class="badge">
  {#each segments as seg}
    <span class="seg" style="background: {STATUS_COLORS[seg.status]}" title={seg.status}>{seg.count}</span>
  {/each}
</span>

<style>
  .badge {
    display: inline-flex;
    border-radius: 4px;
    overflow: hidden;
  }
  .seg {
    min-width: 18px;
    padding: 1px 5px;
    font-family: var(--mono);
    font-size: 11px;
    font-weight: 500;
    line-height: 1.5;
    text-align: center;
    color: #fff;
  }
</style>
