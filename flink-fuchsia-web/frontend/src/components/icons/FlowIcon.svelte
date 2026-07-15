<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <circle cx="3" cy="8" r="2" />
  <circle cx="13" cy="3.5" r="2" />
  <circle cx="13" cy="12.5" r="2" />
  <path d="M5 8 L11 4 M5 8 L11 12" fill="none" stroke="currentColor" stroke-width="1.3" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
