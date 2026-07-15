<script lang="ts">
  import { settings, REFRESH_OPTIONS, nudgeScale, SCALE_STEP, SCALE_MIN, SCALE_MAX } from "../../lib/settings.svelte";
  import GearIcon from "../icons/GearIcon.svelte";

  let { open = $bindable(false), onopen }: { open?: boolean; onopen?: () => void } = $props();

  function toggle() {
    open = !open;
    if (open) onopen?.();
  }
</script>

<button class="gear" class:on={open || settings.paused} onclick={toggle} title="Settings" aria-label="Settings">
  <GearIcon size={16} />
  {#if settings.paused}<span class="dot" title="Auto-refresh paused"></span>{/if}
</button>

{#if open}
  <button class="scrim" aria-label="Close settings" onclick={() => (open = false)}></button>
  <div class="menu set-menu">
    <div class="set-row">
      <span class="set-lbl">Auto-refresh</span>
      <button class="seg-btn" class:on={!settings.paused} onclick={() => (settings.paused = !settings.paused)}>
        {settings.paused ? "Paused" : "On"}
      </button>
    </div>
    <div class="set-row">
      <span class="set-lbl">Interval</span>
      <div class="seg">
        {#each REFRESH_OPTIONS as o}
          <button class="seg-opt num" class:active={settings.intervalMs === o.ms} onclick={() => (settings.intervalMs = o.ms)}
            >{o.label}</button
          >
        {/each}
      </div>
    </div>
    <div class="set-row">
      <span class="set-lbl">Theme</span>
      <div class="seg">
        <button class="seg-opt" class:active={!settings.dark} onclick={() => (settings.dark = false)}>Light</button>
        <button class="seg-opt" class:active={settings.dark} onclick={() => (settings.dark = true)}>Dark</button>
      </div>
    </div>
    <div class="set-row">
      <span class="set-lbl">Size</span>
      <div class="stepper">
        <button class="step" onclick={() => nudgeScale(-SCALE_STEP)} disabled={settings.scale <= SCALE_MIN + 0.001} aria-label="Smaller UI"
          >−</button
        >
        <span class="step-val num">{Math.round(settings.scale * 100)}%</span>
        <button class="step" onclick={() => nudgeScale(SCALE_STEP)} disabled={settings.scale >= SCALE_MAX - 0.001} aria-label="Larger UI"
          >+</button
        >
      </div>
    </div>
  </div>
{/if}

<style>
  .gear {
    position: relative;
    display: grid;
    place-items: center;
    width: 32px;
    height: 32px;
    flex-shrink: 0;
    border: none;
    background: transparent;
    border-radius: var(--radius-sm);
    color: rgba(255, 255, 255, 0.55);
    cursor: pointer;
  }
  .gear:hover,
  .gear.on {
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
  }
  .gear .dot {
    position: absolute;
    top: 5px;
    right: 5px;
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--accent);
    box-shadow: 0 0 0 2px #001529;
  }

  /* Popover opens upward from the sidebar footer (the nearest positioned ancestor). */
  .scrim {
    position: fixed;
    inset: 0;
    background: transparent;
    border: none;
    z-index: 25;
    cursor: default;
  }
  .menu {
    position: absolute;
    left: 6px;
    bottom: calc(100% + 8px);
    width: 256px;
    background: var(--panel);
    border: 1px solid var(--line-strong);
    border-radius: var(--radius);
    box-shadow: var(--shadow-pop);
    padding: 6px;
    z-index: 30;
  }
  .set-menu {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 8px;
  }
  .set-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 5px 4px;
  }
  .set-lbl {
    font-size: 12.5px;
    color: var(--ink-2);
  }
  .seg {
    display: flex;
    gap: 2px;
    padding: 2px;
    background: var(--sunken);
    border-radius: 8px;
  }
  .seg-opt {
    border: none;
    background: transparent;
    color: var(--ink-3);
    font-size: 11px;
    font-weight: 500;
    padding: 4px 8px;
    border-radius: 6px;
    cursor: pointer;
  }
  .seg-opt:hover {
    color: var(--ink);
  }
  .seg-opt.active {
    background: var(--panel);
    color: var(--ink);
    box-shadow: var(--shadow-sm, 0 1px 2px rgba(0, 0, 0, 0.08));
  }
  .seg-btn {
    border: 1px solid var(--line);
    background: var(--sunken);
    color: var(--ink-3);
    font-size: 11px;
    font-weight: 500;
    padding: 4px 12px;
    border-radius: 7px;
    cursor: pointer;
  }
  .seg-btn.on {
    border-color: transparent;
    background: var(--accent-soft);
    color: var(--accent);
  }
  .stepper {
    display: flex;
    align-items: center;
    gap: 2px;
    padding: 2px;
    background: var(--sunken);
    border-radius: 8px;
  }
  .step {
    width: 24px;
    height: 22px;
    border: none;
    background: transparent;
    color: var(--ink-2);
    font-size: 15px;
    line-height: 1;
    border-radius: 6px;
    cursor: pointer;
  }
  .step:hover:not(:disabled) {
    background: var(--panel);
    color: var(--ink);
  }
  .step:disabled {
    opacity: 0.35;
    cursor: default;
  }
  .step-val {
    min-width: 42px;
    text-align: center;
    font-size: 11px;
    color: var(--ink);
  }
</style>
