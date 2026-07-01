<script lang="ts">
  let { name }: { name: string } = $props();
</script>

{#if name === "grid"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><rect x="1.5" y="1.5" width="5" height="5" rx="1" /><rect x="9.5" y="1.5" width="5" height="5" rx="1" /><rect
      x="1.5"
      y="9.5"
      width="5"
      height="5"
      rx="1"
    /><rect x="9.5" y="9.5" width="5" height="5" rx="1" /></svg
  >
{:else if name === "flow"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><circle cx="3" cy="8" r="2" /><circle cx="13" cy="3.5" r="2" /><circle cx="13" cy="12.5" r="2" /><path
      d="M5 8 L11 4 M5 8 L11 12"
      fill="none"
      stroke="currentColor"
      stroke-width="1.3"
    /></svg
  >
{:else if name === "server"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><rect x="1.5" y="2.5" width="13" height="4.5" rx="1.2" /><rect x="1.5" y="9" width="13" height="4.5" rx="1.2" /></svg
  >
{:else if name === "cpu"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><rect x="4" y="4" width="8" height="8" rx="1.5" /><path
      d="M6.5 1.5v2M9.5 1.5v2M6.5 12.5v2M9.5 12.5v2M1.5 6.5h2M1.5 9.5h2M12.5 6.5h2M12.5 9.5h2"
      stroke="currentColor"
      stroke-width="1.2"
    /></svg
  >
{:else if name === "logs"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><rect x="2.5" y="1.5" width="11" height="13" rx="1.5" fill="none" stroke="currentColor" stroke-width="1.3" /><path
      d="M5 5h6M5 8h6M5 11h4"
      stroke="currentColor"
      stroke-width="1.2"
    /></svg
  >
{:else if name === "chart"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><path d="M2 14V2" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" /><path
      d="M2 14h12"
      fill="none"
      stroke="currentColor"
      stroke-width="1.3"
      stroke-linecap="round"
    /><rect x="4" y="8" width="2.4" height="4" rx="0.5" /><rect x="7.8" y="5" width="2.4" height="7" rx="0.5" /><rect
      x="11.6"
      y="9.5"
      width="2.4"
      height="2.5"
      rx="0.5"
    /></svg
  >
{:else if name === "upload"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><path
      d="M8 10.5V3M8 3 5.2 5.8M8 3l2.8 2.8"
      fill="none"
      stroke="currentColor"
      stroke-width="1.4"
      stroke-linecap="round"
      stroke-linejoin="round"
    /><path
      d="M2.7 10v2.5a1 1 0 0 0 1 1h8.6a1 1 0 0 0 1-1V10"
      fill="none"
      stroke="currentColor"
      stroke-width="1.4"
      stroke-linecap="round"
    /></svg
  >
{:else if name === "control"}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><path d="M2 4h12M2 8h12M2 12h12" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" /><circle
      cx="5"
      cy="4"
      r="1.9"
    /><circle cx="11" cy="8" r="1.9" /><circle cx="6.5" cy="12" r="1.9" /></svg
  >
{:else}
  <svg viewBox="0 0 16 16" width="16" height="16"
    ><rect x="2.5" y="2.5" width="11" height="11" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.4" /><circle
      cx="8"
      cy="8"
      r="2.2"
    /></svg
  >
{/if}

<style>
  svg {
    fill: currentColor;
  }
</style>
