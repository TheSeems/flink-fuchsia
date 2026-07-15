<script lang="ts">
  import flinkLogo from "../../assets/flink.svg";
  import type { ClusterOverview, Identity } from "$lib/types";
  import { activeLogsProvider } from "../../lib/plugins.svelte";
  import { isLinkView } from "$lib/plugin-view";
  import { can } from "$lib/auth";
  import NavIcon from "./NavIcon.svelte";
  import MenuFoldIcon from "../icons/MenuFoldIcon.svelte";
  import MenuUnfoldIcon from "../icons/MenuUnfoldIcon.svelte";
  import SidebarAccount from "./SidebarAccount.svelte";

  // Mirrors Flink's dashboard sections so operators navigate by muscle memory.
  export type Section = "overview" | "jobs" | "taskmanagers" | "jobmanager" | "logs" | "submit";

  // `external` marks a launcher (LinkView): opens a URL in a new tab, shown with ↗.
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
  // A logs provider overrides the Logs entry's label/icon; a LinkView one makes it a launcher (↗).
  const logsProvider = $derived(activeLogsProvider());
  // Submit Job only shows for callers who can actually submit; the gate enforces regardless.
  const canSubmit = $derived(can(current, "submit"));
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
    ...(canSubmit ? [{ id: "submit", label: "Submit Job", icon: "upload" }] : []),
    { id: "plugins", label: "Plugins", icon: "plugin" },
  ]);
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
      {#if collapsed}
        <MenuUnfoldIcon size={17} />
      {:else}
        <MenuFoldIcon size={17} />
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
  /* Flink's dark-navy sider (#001529), kept dark in both themes so it reads as "Flink". */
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

  /* Nav scrolls on overflow so the footer stays pinned. */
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
