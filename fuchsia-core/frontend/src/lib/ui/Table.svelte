<script lang="ts">
  // Bordered data table with consistent header/cell chrome. Provide <thead>/<tbody> as children; add
  // class "l" to a th/td for left alignment (default is right). Cells style slotted content via :global.
  import type { Snippet } from "svelte";

  let { children }: { children: Snippet } = $props();
</script>

<div class="wrap">
  <table>{@render children()}</table>
</div>

<style>
  .wrap {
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
  .wrap :global(th) {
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
  .wrap :global(th.l) {
    text-align: left;
  }
  .wrap :global(td) {
    padding: 11px 16px;
    border-bottom: 1px solid var(--line);
    color: var(--ink-2);
    text-align: right;
  }
  .wrap :global(td.l) {
    text-align: left;
  }
  .wrap :global(tbody tr:last-child td) {
    border-bottom: none;
  }
  .wrap :global(tbody tr:hover) {
    background: var(--sunken);
  }
</style>
