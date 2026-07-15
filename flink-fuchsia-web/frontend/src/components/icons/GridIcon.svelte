<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <rect x="1.5" y="1.5" width="5" height="5" rx="1" />
  <rect x="9.5" y="1.5" width="5" height="5" rx="1" />
  <rect x="1.5" y="9.5" width="5" height="5" rx="1" />
  <rect x="9.5" y="9.5" width="5" height="5" rx="1" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
