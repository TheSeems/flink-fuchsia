<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <path
    d="M8 10.5V3M8 3 5.2 5.8M8 3l2.8 2.8"
    fill="none"
    stroke="currentColor"
    stroke-width="1.4"
    stroke-linecap="round"
    stroke-linejoin="round"
  />
  <path d="M2.7 10v2.5a1 1 0 0 0 1 1h8.6a1 1 0 0 0 1-1V10" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
