<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <rect x="1.5" y="2.5" width="13" height="4.5" rx="1.2" />
  <rect x="1.5" y="9" width="13" height="4.5" rx="1.2" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
