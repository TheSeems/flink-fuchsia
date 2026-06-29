<script lang="ts">
  let { label = "Loading…" }: { label?: string } = $props();
</script>

<div class="wrap" role="status" aria-label={label}>
  <span class="spinner"></span>
  {#if label}<span class="label">{label}</span>{/if}
</div>

<style>
  .wrap {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    color: var(--ink-3);
    font-size: 13px;
  }
  .spinner {
    width: 26px;
    height: 26px;
    border: 3px solid var(--line);
    border-top-color: var(--accent);
    border-radius: 50%;
    animation: spin 0.7s linear infinite;
  }
  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }
</style>
