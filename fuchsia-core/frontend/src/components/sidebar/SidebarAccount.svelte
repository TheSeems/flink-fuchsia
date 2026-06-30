<script lang="ts">
  // The sidebar footer: cluster identity, the account button (opens an identity popover with the active
  // auth plugin's control), and the settings gear (auto-refresh / interval / theme / UI scale popovers).
  import type { ClusterOverview, Identity } from "../../lib/types";
  import { settings, REFRESH_OPTIONS, nudgeScale, SCALE_STEP, SCALE_MIN, SCALE_MAX } from "../../lib/settings.svelte";
  import { activeAuthPlugin } from "../../lib/auth-registry.svelte";
  import RenderView from "../common/RenderView.svelte";

  let { current, overview, collapsed }: { current: Identity; overview: ClusterOverview | null; collapsed: boolean } = $props();

  let settingsOpen = $state(false);
  let whoOpen = $state(false);
  // The active auth plugin's account control (sign out / token entry), rendered inside the user menu.
  const AuthControl = $derived(activeAuthPlugin()?.control);
</script>

<div class="foot" class:collapsed>
  <div class="acct">
    <button class="user" class:on={whoOpen} onclick={() => ((whoOpen = !whoOpen), (settingsOpen = false))} title={current.user}>
      <span class="avatar">{current.displayName[0]}</span>
      {#if !collapsed}
        <span class="uname">{current.displayName}</span>
        <svg class="chev" viewBox="0 0 16 16" width="12" height="12"><path d="M4 10l4-4 4 4" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" /></svg>
      {/if}
    </button>
    <button class="gear" class:on={settingsOpen || settings.paused} onclick={() => ((settingsOpen = !settingsOpen), (whoOpen = false))} title="Settings" aria-label="Settings">
      <svg viewBox="0 0 24 24" width="16" height="16"><path fill-rule="evenodd" d="M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.49.49 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.48.48 0 0 0-.48-.41h-3.84a.48.48 0 0 0-.48.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96a.48.48 0 0 0-.59.22L2.74 8.87a.48.48 0 0 0 .12.61l2.03 1.58c-.05.3-.07.62-.07.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.13.22.39.31.62.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.48-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.23.09.49 0 .62-.22l1.92-3.32a.49.49 0 0 0-.12-.61l-2.01-1.58zM12 15.6A3.6 3.6 0 0 1 8.4 12 3.6 3.6 0 0 1 12 8.4a3.6 3.6 0 0 1 3.6 3.6 3.6 3.6 0 0 1-3.6 3.6z" /></svg>
      {#if settings.paused}<span class="dot" title="Auto-refresh paused"></span>{/if}
    </button>
  </div>

  {#if overview && !collapsed}
    <div class="cluster">
      <span class="cname num" title={overview.clusterName}>{overview.clusterName}</span>
      <span class="cver num">flink {overview.flinkVersion}</span>
    </div>
  {/if}

  {#if whoOpen}
    <button class="scrim" aria-label="Close" onclick={() => (whoOpen = false)}></button>
    <div class="menu who-menu">
      <div class="who-head">
        <span class="avatar lg">{current.displayName[0]}</span>
        <span class="who-id">
          <span class="u">{current.displayName}</span>
          <span class="r">{current.roles.length ? current.roles.join(", ") : "read-only"}</span>
        </span>
      </div>
      {#if AuthControl}
        <div class="who-auth"><RenderView view={AuthControl} identity={current} /></div>
      {/if}
    </div>
  {/if}

  {#if settingsOpen}
    <button class="scrim" aria-label="Close settings" onclick={() => (settingsOpen = false)}></button>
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
            <button class="seg-opt num" class:active={settings.intervalMs === o.ms} onclick={() => (settings.intervalMs = o.ms)}>{o.label}</button>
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
          <button class="step" onclick={() => nudgeScale(-SCALE_STEP)} disabled={settings.scale <= SCALE_MIN + 0.001} aria-label="Smaller UI">−</button>
          <span class="step-val num">{Math.round(settings.scale * 100)}%</span>
          <button class="step" onclick={() => nudgeScale(SCALE_STEP)} disabled={settings.scale >= SCALE_MAX - 0.001} aria-label="Larger UI">+</button>
        </div>
      </div>
    </div>
  {/if}
</div>

<style>
  /* ── Footer (cluster + account + settings), pinned at the bottom of the navy sider ───────────── */
  .foot {
    position: relative;
    margin-top: 6px;
    padding-top: 8px;
    border-top: 1px solid rgba(255, 255, 255, 0.08);
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  /* Cluster identity sits at the very bottom as one full-width row: name left, version right. */
  .cluster {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 8px;
    padding: 7px 8px 1px;
    border-top: 1px solid rgba(255, 255, 255, 0.06);
  }
  .cname {
    flex: 0 1 auto;
    min-width: 0;
    font-size: 11px;
    font-weight: 500;
    color: rgba(255, 255, 255, 0.68);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .cver {
    flex-shrink: 0;
    font-size: 10.5px;
    color: rgba(255, 255, 255, 0.38);
  }
  .acct {
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .foot.collapsed .acct {
    flex-direction: column;
    gap: 4px;
  }
  .user {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 5px 7px 5px 5px;
    border: none;
    background: transparent;
    border-radius: var(--radius-sm);
    cursor: pointer;
  }
  .foot.collapsed .user {
    flex: none;
    padding: 5px;
  }
  .user:hover,
  .user.on {
    background: rgba(255, 255, 255, 0.08);
  }
  .avatar {
    width: 28px;
    height: 28px;
    border-radius: 50%;
    display: grid;
    place-items: center;
    font-weight: 600;
    font-size: 13px;
    color: #fff;
    background: var(--accent);
    flex-shrink: 0;
  }
  .uname {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    font-weight: 500;
    color: #fff;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .chev {
    color: rgba(255, 255, 255, 0.4);
    flex-shrink: 0;
  }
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
  .gear svg {
    fill: currentColor;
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

  /* ── Popovers (open upward from the footer, over the content area) ────────────────────────────── */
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
  .who-menu {
    padding: 0;
    overflow: hidden;
  }
  .who-head {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 13px 14px;
    border-bottom: 1px solid var(--line);
  }
  .avatar.lg {
    width: 34px;
    height: 34px;
    font-size: 15px;
  }
  .who-id {
    display: flex;
    flex-direction: column;
    line-height: 1.25;
    min-width: 0;
  }
  .who-id .u {
    font-size: 13px;
    font-weight: 600;
    color: var(--ink);
  }
  .who-id .r {
    font-size: 11.5px;
    color: var(--ink-3);
    text-transform: capitalize;
  }
  .who-auth {
    padding: 12px 14px;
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
