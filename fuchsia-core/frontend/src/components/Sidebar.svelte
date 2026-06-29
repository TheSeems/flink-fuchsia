<script lang="ts">
  import flinkLogo from "../assets/flink.svg";
  import type { ClusterOverview, Identity } from "../lib/types";
  import { settings, REFRESH_OPTIONS, nudgeScale, SCALE_STEP, SCALE_MIN, SCALE_MAX } from "../lib/settings.svelte";
  import { activeAuthPlugin } from "../lib/auth-registry.svelte";
  import { activeLogsProvider } from "../lib/plugins.svelte";
  import { isLinkView } from "../lib/plugin-view";
  import RenderView from "./RenderView.svelte";

  // Mirrors Flink's dashboard sections so existing operators navigate by muscle memory.
  export type Section = "overview" | "jobs" | "taskmanagers" | "jobmanager" | "logs";

  // A nav target is a built-in Section or a plugin's id. `external` marks a launcher (LinkView): opens
  // a URL in a new tab, shown with an ↗ indicator.
  export type PluginNav = { id: string; label: string; icon?: string; external?: boolean };

  let {
    active,
    runningJobs,
    plugins = [],
    collapsed,
    current,
    overview,
    onnav,
    ontoggle,
  }: {
    active: string;
    runningJobs: number;
    plugins?: PluginNav[];
    collapsed: boolean;
    current: Identity;
    overview: ClusterOverview | null;
    onnav: (s: string) => void;
    ontoggle: () => void;
  } = $props();

  let settingsOpen = $state(false);
  let whoOpen = $state(false);
  // The active auth plugin's account control (sign out / token entry), rendered inside the user menu.
  const AuthControl = $derived(activeAuthPlugin()?.control);

  type NavItem = { id: string; label: string; icon: string; badge?: () => number; external?: boolean };
  // A logs provider overrides the Logs entry's label/icon; a LinkView provider makes it a launcher (↗).
  const logsProvider = $derived(activeLogsProvider());
  const builtins = $derived<NavItem[]>([
    { id: "overview", label: "Overview", icon: "grid" },
    { id: "jobs", label: "Jobs", icon: "flow", badge: () => runningJobs },
    { id: "taskmanagers", label: "Task Managers", icon: "server" },
    { id: "jobmanager", label: "Job Manager", icon: "cpu" },
    {
      id: "logs",
      label: logsProvider?.label ?? "Logs",
      icon: logsProvider?.icon ?? "logs",
      external: logsProvider != null && isLinkView(logsProvider.view),
    },
    { id: "plugins", label: "Plugins", icon: "plugin" },
  ]);
  // Plugin entries render below the built-ins, separated.
  const items = $derived<NavItem[]>([
    ...builtins,
    ...plugins.map((p) => ({ id: p.id, label: p.label, icon: p.icon ?? "plugin", external: p.external })),
  ]);
</script>

<nav class="side" class:collapsed>
  <div class="head">
    <div class="brand">
      <img class="mark" src={flinkLogo} alt="" width="22" height="22" />
      {#if !collapsed}<span class="word">Flink <b>Fuchsia</b></span>{/if}
    </div>
    <button class="toggle" onclick={ontoggle} title={collapsed ? "Expand" : "Collapse"} aria-label="Toggle sidebar">
      <!-- ant-design menu-unfold (collapsed, chevron ▸) / menu-fold (expanded, chevron ◂) — Flink's icons. -->
      {#if collapsed}
        <svg viewBox="0 0 1024 1024" width="17" height="17"><path d="M408 442h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8zm-8 204c0 4.4 3.6 8 8 8h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56zm504-486H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zm0 632H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zM142.4 642.1L298.7 519a8.84 8.84 0 000-13.9L142.4 381.9c-5.8-4.6-14.4-.5-14.4 6.9v246.3a8.9 8.9 0 0014.4 7z" /></svg>
      {:else}
        <svg viewBox="0 0 1024 1024" width="17" height="17"><path d="M408 442h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8zm-8 204c0 4.4 3.6 8 8 8h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56zm504-486H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zm0 632H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zM115.4 518.9L271.7 642c5.8 4.6 14.4.5 14.4-6.9V388.9c0-7.4-8.6-11.5-14.4-6.9L115.4 505.1a8.74 8.74 0 000 13.8z" /></svg>
      {/if}
    </button>
  </div>

  <div class="nav">
    {#each items as it, i}
      {#if i === builtins.length && plugins.length > 0}
        <div class="nav-sep" role="separator"></div>
      {/if}
      <button class="item" class:active={active === it.id} onclick={() => onnav(it.id)} title={collapsed ? it.label : ""}>
        <span class="ic">
          {#if it.icon === "grid"}
            <svg viewBox="0 0 16 16" width="16" height="16"><rect x="1.5" y="1.5" width="5" height="5" rx="1" /><rect x="9.5" y="1.5" width="5" height="5" rx="1" /><rect x="1.5" y="9.5" width="5" height="5" rx="1" /><rect x="9.5" y="9.5" width="5" height="5" rx="1" /></svg>
          {:else if it.icon === "flow"}
            <svg viewBox="0 0 16 16" width="16" height="16"><circle cx="3" cy="8" r="2" /><circle cx="13" cy="3.5" r="2" /><circle cx="13" cy="12.5" r="2" /><path d="M5 8 L11 4 M5 8 L11 12" fill="none" stroke="currentColor" stroke-width="1.3" /></svg>
          {:else if it.icon === "server"}
            <svg viewBox="0 0 16 16" width="16" height="16"><rect x="1.5" y="2.5" width="13" height="4.5" rx="1.2" /><rect x="1.5" y="9" width="13" height="4.5" rx="1.2" /></svg>
          {:else if it.icon === "cpu"}
            <svg viewBox="0 0 16 16" width="16" height="16"><rect x="4" y="4" width="8" height="8" rx="1.5" /><path d="M6.5 1.5v2M9.5 1.5v2M6.5 12.5v2M9.5 12.5v2M1.5 6.5h2M1.5 9.5h2M12.5 6.5h2M12.5 9.5h2" stroke="currentColor" stroke-width="1.2" /></svg>
          {:else if it.icon === "logs"}
            <svg viewBox="0 0 16 16" width="16" height="16"><rect x="2.5" y="1.5" width="11" height="13" rx="1.5" fill="none" stroke="currentColor" stroke-width="1.3" /><path d="M5 5h6M5 8h6M5 11h4" stroke="currentColor" stroke-width="1.2" /></svg>
          {:else if it.icon === "chart"}
            <svg viewBox="0 0 16 16" width="16" height="16"><path d="M2 14V2" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" /><path d="M2 14h12" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" /><rect x="4" y="8" width="2.4" height="4" rx="0.5" /><rect x="7.8" y="5" width="2.4" height="7" rx="0.5" /><rect x="11.6" y="9.5" width="2.4" height="2.5" rx="0.5" /></svg>
          {:else if it.icon === "control"}
            <svg viewBox="0 0 16 16" width="16" height="16"><path d="M2 4h12M2 8h12M2 12h12" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" /><circle cx="5" cy="4" r="1.9" /><circle cx="11" cy="8" r="1.9" /><circle cx="6.5" cy="12" r="1.9" /></svg>
          {:else}
            <svg viewBox="0 0 16 16" width="16" height="16"><rect x="2.5" y="2.5" width="11" height="11" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.4" /><circle cx="8" cy="8" r="2.2" /></svg>
          {/if}
        </span>
        {#if !collapsed}
          <span class="lbl">{it.label}</span>
          {#if it.external}<span class="ext" title="Opens in a new tab" aria-label="opens in a new tab">↗</span>{/if}
          {#if it.badge && it.badge() > 0}<span class="badge num">{it.badge()}</span>{/if}
        {/if}
      </button>
    {/each}
  </div>

  <!-- Footer: cluster identity + account + settings — the chrome that used to live in the top bar. -->
  <div class="foot">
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
</nav>

<style>
  /* Flink's signature dark-navy sider (#001529), kept dark in both themes so it reads as "Flink".
     Fuchsia's accent carries the active state. */
  .side {
    width: 196px;
    flex-shrink: 0;
    background: #001529;
    border-right: 1px solid rgba(255, 255, 255, 0.06);
    padding: 10px;
    display: flex;
    flex-direction: column;
    transition: width 0.12s ease;
  }
  .side.collapsed {
    width: 56px;
  }
  /* Flink's logo strip: brand on the left, collapse toggle on the right — sitting in the navy sider. */
  .head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 2px 2px 10px;
    margin-bottom: 6px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  }
  .side.collapsed .head {
    flex-direction: column;
    gap: 9px;
    padding: 2px 0 10px;
  }
  .brand {
    display: flex;
    align-items: center;
    gap: 8px;
    flex: 1;
    min-width: 0;
  }
  .mark {
    width: 22px;
    height: 22px;
    flex-shrink: 0;
    display: block;
  }
  .word {
    font-family: var(--display);
    font-weight: 400;
    font-size: 15px;
    letter-spacing: -0.01em;
    color: rgba(255, 255, 255, 0.72);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .word b {
    font-weight: 600;
    color: #fff;
  }
  .toggle {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    flex-shrink: 0;
    border: none;
    background: transparent;
    border-radius: var(--radius-sm);
    color: rgba(255, 255, 255, 0.5);
    cursor: pointer;
  }
  .toggle:hover {
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
  }
  .toggle svg {
    fill: currentColor;
  }

  /* Nav list takes the middle, scrolling if it ever overflows, so the footer stays pinned. */
  .nav {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  .item {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 8px 9px;
    border: none;
    background: transparent;
    border-radius: var(--radius-sm);
    color: rgba(255, 255, 255, 0.65);
    font-size: 13px;
    font-weight: 500;
    cursor: pointer;
    text-align: left;
    position: relative;
  }
  .side.collapsed .item {
    justify-content: center;
  }
  .item:hover {
    background: rgba(255, 255, 255, 0.08);
    color: #fff;
  }
  .item.active,
  .item.active:hover {
    background: var(--accent);
    color: #fff;
  }
  .ic {
    display: grid;
    place-items: center;
    color: currentColor;
  }
  .ic svg {
    fill: currentColor;
  }
  .lbl {
    flex: 1;
  }
  .ext {
    font-size: 11px;
    line-height: 1;
    opacity: 0.55;
  }
  .badge {
    font-size: 10.5px;
    font-weight: 500;
    color: rgba(255, 255, 255, 0.75);
    background: rgba(255, 255, 255, 0.12);
    border-radius: 999px;
    padding: 1px 7px;
  }
  .item.active .badge {
    background: rgba(255, 255, 255, 0.22);
    color: #fff;
  }
  .nav-sep {
    height: 1px;
    margin: 7px 6px;
    background: rgba(255, 255, 255, 0.1);
  }

  /* ── Footer (cluster + account + settings) ───────────────────────────────── */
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
  .side.collapsed .acct {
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
  .side.collapsed .user {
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

  /* ── Popovers (open upward from the footer, over the content area) ────────── */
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
