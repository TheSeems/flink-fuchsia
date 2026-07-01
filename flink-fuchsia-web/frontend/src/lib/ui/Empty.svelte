<script lang="ts">
  // Centered "nothing here" / loading placeholder on a dashed card. For standalone empty states (not
  // table-row placeholders — those stay as a cell).
  import type { Snippet } from "svelte";

  let { children }: { children: Snippet } = $props();
</script>

<div class="empty">{@render children()}</div>

<style>
  .empty {
    text-align: center;
    color: var(--ink-3);
    padding: 28px;
    font-size: 13px;
    background: var(--panel);
    border: 1px dashed var(--line-strong);
    border-radius: var(--radius);
  }
</style>
