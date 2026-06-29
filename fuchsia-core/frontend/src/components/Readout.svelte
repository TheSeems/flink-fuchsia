<script lang="ts">
  import type { Snippet } from "svelte";
  let {
    label,
    value,
    sub = "",
    accent = false,
    tone = "",
    title = "",
    trail,
  }: {
    label: string;
    value: string;
    sub?: string;
    accent?: boolean;
    tone?: string; // optional color override for the value
    title?: string; // optional hover text (e.g. the full FQDN behind a short value)
    trail?: Snippet;
  } = $props();
</script>

<div class="cell">
  <div class="label eyebrow">{label}</div>
  <div class="row">
    <span class="value num" class:accent class:hoverable={title} {title} style={tone ? `color: ${tone}` : ""}>{value}</span>
    {#if trail}<span class="trail">{@render trail()}</span>{/if}
  </div>
  {#if sub}<div class="sub">{sub}</div>{/if}
</div>

<style>
  .cell {
    flex: 1;
    min-width: 0;
    padding: 14px 18px;
  }
  .row {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 10px;
    margin-top: 7px;
  }
  .value {
    font-size: 21px;
    font-weight: 500;
    line-height: 1;
    color: var(--ink);
    letter-spacing: -0.01em;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .value.accent {
    color: var(--accent);
  }
  .value.hoverable {
    cursor: help;
  }
  .trail {
    flex-shrink: 0;
    display: flex;
    align-items: flex-end;
  }
  .sub {
    font-size: 11.5px;
    color: var(--ink-3);
    margin-top: 6px;
  }
</style>
