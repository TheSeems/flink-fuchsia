<script lang="ts">
  // The standard bordered surface (panel + line + radius + card shadow). `pad` adds inner padding for
  // free-form content; leave it off for flush content like tables or metric strips.
  import type { Snippet } from "svelte";

  let { pad = false, children }: { pad?: boolean; children: Snippet } = $props();
</script>

<div class="card" class:pad>{@render children()}</div>

<style>
  .card {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  .card.pad {
    padding: 18px 20px;
  }
</style>
