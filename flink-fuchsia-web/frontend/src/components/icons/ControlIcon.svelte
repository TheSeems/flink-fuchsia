<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <path d="M2 4h12M2 8h12M2 12h12" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
  <circle cx="5" cy="4" r="1.9" />
  <circle cx="11" cy="8" r="1.9" />
  <circle cx="6.5" cy="12" r="1.9" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
