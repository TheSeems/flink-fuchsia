<script lang="ts">
  // Side panel with the collapsed half filled — "show the list" affordance.
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <rect x="1.5" y="2" width="5" height="12" rx="1.2" />
  <rect x="8.5" y="2" width="6" height="12" rx="1.2" fill="none" stroke="currentColor" stroke-width="1.3" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
