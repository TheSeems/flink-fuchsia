<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <rect x="2.5" y="1.5" width="11" height="13" rx="1.5" fill="none" stroke="currentColor" stroke-width="1.3" />
  <path d="M5 5h6M5 8h6M5 11h4" stroke="currentColor" stroke-width="1.2" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
