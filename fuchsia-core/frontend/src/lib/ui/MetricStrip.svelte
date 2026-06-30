<script lang="ts">
  // A horizontal strip of metric Readouts on one card surface, divided by hairlines. Put <Readout>s
  // (or anything rendering a `.cell`) inside. Layout-only spacing is the parent's job.
  import type { Snippet } from "svelte";

  let { children }: { children: Snippet } = $props();
</script>

<div class="strip">{@render children()}</div>

<style>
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
</style>
