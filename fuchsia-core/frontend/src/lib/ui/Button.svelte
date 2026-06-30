<script lang="ts">
  // Shared action button. Variants: default / primary / danger; sizes: md / sm; `locked` is the
  // dashed "you lack permission" look. Content (icon + label) goes in the default slot.
  import type { Snippet } from "svelte";

  let {
    variant = "default",
    size = "md",
    locked = false,
    disabled = false,
    title = "",
    type = "button",
    onclick,
    children,
  }: {
    variant?: "default" | "primary" | "danger";
    size?: "md" | "sm";
    locked?: boolean;
    disabled?: boolean;
    title?: string;
    type?: "button" | "submit";
    onclick?: (e: MouseEvent) => void;
    children: Snippet;
  } = $props();
</script>

<button class="btn {variant} {size}" class:locked {type} {title} {disabled} {onclick}>
  {@render children()}
</button>

<style>
  .btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 7px 13px;
    border-radius: var(--radius-sm);
    border: 1px solid var(--line-strong);
    background: var(--panel);
    color: var(--ink);
    font-size: 12.5px;
    font-weight: 500;
    cursor: pointer;
    box-shadow: var(--shadow-card);
  }
  .btn:hover:not(:disabled) {
    background: var(--sunken);
  }
  .btn.primary {
    background: var(--accent);
    border-color: var(--accent);
    color: #fff;
    box-shadow: none;
  }
  .btn.primary:hover:not(:disabled) {
    filter: brightness(1.06);
    background: var(--accent);
  }
  .btn.danger:hover:not(:disabled) {
    color: var(--danger);
    border-color: var(--danger);
    background: var(--danger-soft);
  }
  .btn.sm {
    padding: 4px 10px;
    font-size: 11.5px;
    box-shadow: none;
  }
  .btn.locked {
    color: var(--ink-3);
    background: transparent;
    border-style: dashed;
    box-shadow: none;
    cursor: not-allowed;
  }
  .btn:disabled {
    cursor: not-allowed;
  }
  /* Icons sit muted, brightening with the button on hover. */
  .btn :global(svg) {
    color: var(--ink-3);
  }
  .btn:hover:not(:disabled) :global(svg),
  .btn.primary :global(svg) {
    color: inherit;
  }
</style>
