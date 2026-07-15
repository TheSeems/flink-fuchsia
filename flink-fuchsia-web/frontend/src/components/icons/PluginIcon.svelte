<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <rect x="2.5" y="2.5" width="11" height="11" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.4" />
  <circle cx="8" cy="8" r="2.2" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
