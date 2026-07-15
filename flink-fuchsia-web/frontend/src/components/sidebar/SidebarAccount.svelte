<script lang="ts">
  import type { ClusterOverview, Identity } from "$lib/types";
  import { activeAuthPlugin } from "../../lib/auth-registry.svelte";
  import IdentityBadge from "./IdentityBadge.svelte";
  import SidebarSettings from "./SidebarSettings.svelte";
  import ChevronUpIcon from "../icons/ChevronUpIcon.svelte";
  import RenderView from "../common/RenderView.svelte";

  let {
    current,
    overview,
    collapsed,
  }: {
    current: Identity;
    overview: ClusterOverview | null;
    collapsed: boolean;
  } = $props();

  let settingsOpen = $state(false);
  let whoOpen = $state(false);
  const AuthControl = $derived(activeAuthPlugin()?.control);
  const identityBadge = $derived(activeAuthPlugin()?.identityBadge);
</script>

<div class="foot" class:collapsed>
  <div class="acct">
    {#if identityBadge}
      {#if !collapsed}
        <IdentityBadge badge={identityBadge} />
      {/if}
    {:else}
      <button class="user" class:on={whoOpen} onclick={() => ((whoOpen = !whoOpen), (settingsOpen = false))} title={current.user}>
        <span class="avatar">{current.displayName[0]}</span>
        {#if !collapsed}
          <span class="uname">{current.displayName}</span>
          <span class="chev"><ChevronUpIcon size={12} /></span>
        {/if}
      </button>
    {/if}
    <SidebarSettings bind:open={settingsOpen} onopen={() => (whoOpen = false)} />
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
        <div class="who-auth">
          <RenderView view={AuthControl} identity={current} />
        </div>
      {/if}
    </div>
  {/if}
</div>

<style>
  .foot {
    position: relative;
    margin-top: 6px;
    padding-top: 8px;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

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
    display: flex;
    color: rgba(255, 255, 255, 0.4);
    flex-shrink: 0;
  }

  /* Popovers open upward from the footer, over the content area. */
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
</style>
