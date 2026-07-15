<script lang="ts">
  let { size = 16 }: { size?: number } = $props();
</script>

<svg viewBox="0 0 16 16" width={size} height={size} aria-hidden="true">
  <path d="M2 14V2" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
  <path d="M2 14h12" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
  <rect x="4" y="8" width="2.4" height="4" rx="0.5" />
  <rect x="7.8" y="5" width="2.4" height="7" rx="0.5" />
  <rect x="11.6" y="9.5" width="2.4" height="2.5" rx="0.5" />
</svg>

<style>
  svg {
    fill: currentColor;
  }
</style>
