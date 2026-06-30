<script lang="ts">
  import type { JobStatus } from "../../lib/types";
  import { statusColor } from "../../lib/status";
  let { status, subtle = false }: { status: JobStatus; subtle?: boolean } = $props();

  // Flink's status color; soft translucent fill derived from it so it works in light + dark.
  const c = $derived(statusColor(status));
  const bg = $derived(`color-mix(in srgb, ${c} 14%, transparent)`);

  const label = (s: string) => s.charAt(0) + s.slice(1).toLowerCase();
</script>

<span class="pill" class:subtle style="--c: {c}; --b: {bg}">
  <span class="dot"></span>
  {label(status)}
</span>

<style>
  .pill {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 2px 9px 2px 8px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 500;
    color: var(--c);
    background: var(--b);
  }
  .pill.subtle {
    background: transparent;
    padding: 0;
    color: var(--ink-2);
  }
  .dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--c);
  }
</style>
