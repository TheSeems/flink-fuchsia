<script lang="ts">
  // Per-vertex subtask partition, like Flink's task-badge: one colored segment per non-zero status,
  // showing the count, background = the status color, tooltip = the status name.
  import { STATUS_COLORS, TASK_STATUS_ORDER } from "../../lib/status";

  let { tasks }: { tasks: Record<string, number> } = $props();

  // Flink is inconsistent: /jobs/overview returns these counts with lowercase keys ({running: 66}),
  // while /jobs/:id vertices use UPPERCASE ({RUNNING: 2}). Normalize so the badge works for both.
  const counts = $derived(
    Object.fromEntries(Object.entries(tasks ?? {}).map(([k, v]) => [k.toUpperCase(), Number(v) || 0])),
  );
  const segments = $derived(
    TASK_STATUS_ORDER.filter((s) => (counts[s] ?? 0) > 0).map((s) => ({ status: s, count: counts[s] })),
  );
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
