<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <circle cx="8" cy="8" r="6.5" fill="none" stroke="currentColor" stroke-width="1.3" />
  <path d="M8 7.2v3.4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
  <circle cx="8" cy="5" r="0.9" fill="currentColor" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
