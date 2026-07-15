<script lang="ts">
  let { size = 14 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 14 14" width={size} height={size} aria-hidden="true">
  <path d="M3 3l8 8M11 3l-8 8" stroke="currentColor" stroke-width="1.6" fill="none" stroke-linecap="round" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
