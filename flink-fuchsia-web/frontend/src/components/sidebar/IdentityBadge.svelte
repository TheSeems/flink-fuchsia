<script lang="ts">
  import type { IdentityBadgeSpec } from "$lib/auth-registry.svelte";
  import InfoIcon from "../icons/InfoIcon.svelte";

  let { badge }: { badge: IdentityBadgeSpec } = $props();
</script>

<span class="id-badge tone-{badge.tone ?? 'neutral'}" title={badge.hint ?? badge.label}>
  <span class="label">{badge.label}</span>
  {#if badge.hint}
    <span class="info"><InfoIcon size={12} /></span>
  {/if}
</span>

<style>
  /* Lives in the always-dark sidebar, so colors are dark-tuned literals, not theme tokens. */
  .id-badge {
    flex: 1;
    min-width: 0;
    align-self: center;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 5px;
    padding: 4px 10px;
    border: 1px solid rgba(255, 255, 255, 0.14);
    border-radius: 999px;
    font-size: 11px;
    font-weight: 500;
    color: rgba(255, 255, 255, 0.55);
    cursor: default;
  }

  .id-badge.tone-danger {
    border-color: rgba(240, 101, 118, 0.45);
    background: rgba(240, 101, 118, 0.08);
    color: #f06576;
  }

  .label {
    min-width: 0;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .info {
    display: flex;
    flex-shrink: 0;
    opacity: 0.75;
  }
</style>
