<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <path
    d="M8 2v7M5 6l3 3 3-3M3 13h10"
    fill="none"
    stroke="currentColor"
    stroke-width="1.4"
    stroke-linecap="round"
    stroke-linejoin="round"
  />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
