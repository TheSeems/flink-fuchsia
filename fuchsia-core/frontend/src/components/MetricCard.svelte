<script lang="ts">
  let {
    label,
    value,
    sub = "",
    accent = false,
  }: { label: string; value: string; sub?: string; accent?: boolean } = $props();
</script>

<div class="card" class:accent>
  <div class="label">{label}</div>
  <div class="value">{value}</div>
  {#if sub}<div class="sub">{sub}</div>{/if}
</div>

<style>
  .card {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    padding: 15px 17px;
    min-width: 0;
  }
  .label {
    font-size: 12px;
    color: var(--text-3);
  }
  .value {
    font-size: 22px;
    font-weight: 600;
    letter-spacing: -0.02em;
    margin-top: 7px;
    line-height: 1.1;
    color: var(--text);
    font-variant-numeric: tabular-nums;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .card.accent .value {
    color: var(--accent);
  }
  .sub {
    font-size: 12px;
    color: var(--text-3);
    margin-top: 5px;
  }
</style>
