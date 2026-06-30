<script lang="ts">
  // Centered modal dialog over a dimmed backdrop. The backdrop is a real <button> (keyboard-accessible,
  // closes on click); Escape closes too. Body goes in the default slot, optional actions in `footer`.
  import type { Snippet } from "svelte";

  let {
    title,
    onclose,
    children,
    footer,
  }: {
    title: string;
    onclose: () => void;
    children: Snippet;
    footer?: Snippet;
  } = $props();
</script>

<svelte:window onkeydown={(e) => e.key === "Escape" && onclose()} />
<div class="scrim">
  <button class="backdrop" aria-label="Close dialog" onclick={onclose}></button>
  <div class="modal" role="dialog" aria-modal="true" aria-label={title} tabindex="-1">
    <h3>{title}</h3>
    {@render children()}
    {#if footer}<div class="footer">{@render footer()}</div>{/if}
  </div>
</div>

<style>
  .scrim {
    position: fixed;
    inset: 0;
    z-index: 50;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(0, 0, 0, 0.45);
  }
  .backdrop {
    position: absolute;
    inset: 0;
    border: none;
    padding: 0;
    background: transparent;
    cursor: default;
  }
  .modal {
    position: relative;
    z-index: 1;
    width: 420px;
    max-width: calc(100vw - 32px);
    padding: 20px;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
  }
  .modal h3 {
    margin: 0 0 6px;
    font-size: 15px;
    font-weight: 600;
  }
  .footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 18px;
  }
</style>
