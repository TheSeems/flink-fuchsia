<script lang="ts">
  import flinkLogo from "../../assets/flink.svg";
  import type { ClusterOverview, Identity } from "../../lib/types";
  import { activeLogsProvider } from "../../lib/plugins.svelte";
  import { isLinkView } from "../../lib/plugin-view";
  import NavIcon from "./NavIcon.svelte";
  import SidebarAccount from "./SidebarAccount.svelte";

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
        <span class="ic"><NavIcon name={it.icon} /></span>
        {#if !collapsed}
          <span class="lbl">{it.label}</span>
          {#if it.external}<span class="ext" title="Opens in a new tab" aria-label="opens in a new tab">↗</span>{/if}
          {#if it.badge && it.badge() > 0}<span class="badge num">{it.badge()}</span>{/if}
        {/if}
      </button>
    {/each}
  </div>

  <SidebarAccount {current} {overview} {collapsed} />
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

</style>
