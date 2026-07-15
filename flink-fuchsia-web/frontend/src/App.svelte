<script lang="ts">
  import { activeProvider } from "./lib/auth-registry.svelte";
  import { credentialsVersion } from "./lib/auth-state.svelte";
  import { uiPlugins, activeLogsProvider } from "./lib/plugins.svelte";
  import { isLinkView } from "$lib/plugin-view";
  import { settings, applyAppearance } from "./lib/settings.svelte";
  import { nav, parseHash, bindHashSync } from "./lib/route.svelte";
  import { createClusterStore } from "./lib/cluster-store.svelte";
  import type { Identity } from "$lib/types";
  import Sidebar from "./components/sidebar/Sidebar.svelte";
  import RenderView from "./components/common/RenderView.svelte";
  import Spinner from "./components/common/Spinner.svelte";
  import JobRail from "./components/job/JobRail.svelte";
  import JobDetailView from "./components/job/JobDetail.svelte";
  import OverviewView from "./components/views/OverviewView.svelte";
  import TaskManagersView from "./components/views/TaskManagersView.svelte";
  import JobManagerView from "./components/views/JobManagerView.svelte";
  import LogsView from "./components/views/LogsView.svelte";
  import PluginsView from "./components/views/PluginsView.svelte";
  import SubmitJobView from "./components/views/SubmitJobView.svelte";

  let current = $state<Identity | null>(null);
  // Initial view from the URL hash so deep links land in the right place.
  const initialRoute = parseHash();
  nav.tab = initialRoute.tab;
  // A built-in section ("overview"/"jobs"/…) or a plugin's id.
  let section = $state<string>(initialRoute.section);
  let selectedId = $state<string | null>(initialRoute.job);
  const plugins = $derived(uiPlugins(current));
  const activePlugin = $derived(plugins.find((p) => p.id === section) ?? null);

  let now = $state(Date.now());
  let pollTick = $state(0);
  let toast = $state<{ msg: string; ok: boolean } | null>(null);
  let toastTimer: ReturnType<typeof setTimeout> | undefined;
  let navCollapsed = $state(false);

  // Cluster + job-detail data and polling live in the store; App just reads its reactive fields.
  const store = createClusterStore({
    identity: () => current,
    selectedId: () => selectedId,
    selectJob: (id) => (selectedId = id),
    tick: () => pollTick,
  });

  async function bootstrap() {
    try {
      current = await activeProvider().currentIdentity();
      store.error = null;
    } catch {
      store.error = "Couldn't reach the cluster. Is the Flink JobManager running?";
    }
  }

  $effect(() => {
    credentialsVersion(); // re-resolve identity when a token is entered / cleared
    bootstrap();
  });

  $effect(() => {
    const clock = setInterval(() => (now += 5000), 5000); // coarse clock for "x ago" labels
    const poll = setInterval(() => {
      if (!settings.paused) pollTick += 1;
    }, settings.intervalMs);
    return () => {
      clearInterval(clock);
      clearInterval(poll);
    };
  });

  bindHashSync({
    section: () => section,
    setSection: (s) => (section = s),
    job: () => selectedId,
    setJob: (j) => (selectedId = j),
  });
  applyAppearance();

  function onKey(e: KeyboardEvent) {
    const t = e.target as HTMLElement | null;
    if (t && /^(INPUT|SELECT|TEXTAREA)$/.test(t.tagName)) return;
    if (section !== "jobs" || store.jobs.length === 0) return;
    const down = e.key === "j" || e.key === "ArrowDown";
    const up = e.key === "k" || e.key === "ArrowUp";
    if (!down && !up) return;
    e.preventDefault();
    const i = Math.max(
      0,
      store.jobs.findIndex((x) => x.id === selectedId),
    );
    selectedId = store.jobs[Math.min(store.jobs.length - 1, Math.max(0, i + (down ? 1 : -1)))].id;
  }

  function openJob(id: string) {
    selectedId = id;
    section = "jobs";
  }
  function onaction(message: string, ok: boolean) {
    toast = { msg: message, ok };
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => (toast = null), 3400);
  }
</script>

<svelte:window onkeydown={onKey} />

{#if !current}
  <div class="boot">
    <div class="boot-card">
      {#if store.error}
        <div class="boot-mark err"></div>
        <div class="boot-title">Can't reach the cluster</div>
        <div class="boot-sub">{store.error}</div>
        <button class="boot-retry" onclick={bootstrap}>Retry</button>
      {:else}
        <div class="boot-mark"></div>
        <div class="boot-sub">Connecting to Flink…</div>
      {/if}
    </div>
  </div>
{:else}
  <div class="shell">
    <Sidebar
      active={section}
      runningJobs={store.jobs.filter((j) => j.status === "RUNNING").length}
      plugins={plugins.map((p) => ({ id: p.id, label: p.label, icon: p.icon, external: isLinkView(p.view) }))}
      collapsed={navCollapsed}
      {current}
      overview={store.overview}
      onnav={(s) => {
        // A LinkView opens its URL in a new tab instead of switching sections.
        const view = s === "logs" ? (activeLogsProvider()?.view ?? null) : (plugins.find((x) => x.id === s)?.view ?? null);
        if (view && isLinkView(view)) {
          window.open(view.href, "_blank", "noopener");
          return;
        }
        section = s;
      }}
      ontoggle={() => (navCollapsed = !navCollapsed)}
    />

    <div class="main-col">
      {#if store.error}
        <div class="banner" role="status">{store.error}</div>
      {/if}

      <div class="content">
        {#if section === "overview" && store.overview}
          <OverviewView overview={store.overview} jobs={store.jobs} onopen={openJob} />
        {:else if section === "jobs"}
          <div class="split">
            <JobRail jobs={store.jobs} {selectedId} onselect={(id) => (selectedId = id)} />
            <main class="main">
              {#if store.detail}
                <JobDetailView job={store.detail} identity={current} {now} {onaction} />
              {:else if selectedId}
                <div class="placeholder"><Spinner label="Loading job…" /></div>
              {:else}
                <div class="placeholder">Select a job to inspect its dataflow.</div>
              {/if}
            </main>
          </div>
        {:else if section === "taskmanagers"}
          <TaskManagersView tms={store.tms} />
        {:else if section === "jobmanager" && store.overview}
          <JobManagerView overview={store.overview} config={store.config} identity={current} />
        {:else if section === "logs"}
          {@const lp = activeLogsProvider()}
          {#if lp?.view && !isLinkView(lp.view)}
            <RenderView view={lp.view} identity={current} />
          {:else}
            <LogsView identity={current} />
          {/if}
        {:else if section === "submit"}
          <SubmitJobView identity={current} onopen={openJob} />
        {:else if section === "plugins"}
          <PluginsView identity={current} />
        {:else if activePlugin?.view && !isLinkView(activePlugin.view)}
          <RenderView view={activePlugin.view} identity={current} />
        {/if}
      </div>
    </div>
  </div>

  {#if toast}
    <div class="toast" class:err={!toast.ok}>{toast.msg}</div>
  {/if}
{/if}

<style>
  .shell {
    display: flex;
    flex-direction: row;
    height: 100%;
  }
  .main-col {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;
    min-height: 0;
  }
  .boot {
    height: 100%;
    display: grid;
    place-items: center;
    background: var(--canvas);
  }
  .boot-card {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    padding: 36px 44px;
  }
  .boot-mark {
    width: 22px;
    height: 22px;
    border-radius: 6px;
    background: var(--accent);
    box-shadow: 0 0 0 5px var(--accent-soft);
    animation: pulse 1.4s ease-in-out infinite;
  }
  .boot-mark.err {
    background: var(--danger);
    box-shadow: 0 0 0 5px var(--danger-soft);
    animation: none;
  }
  @keyframes pulse {
    0%,
    100% {
      opacity: 1;
    }
    50% {
      opacity: 0.4;
    }
  }
  .boot-title {
    font-family: var(--display);
    font-size: 17px;
    font-weight: 600;
    color: var(--ink);
  }
  .boot-sub {
    font-size: 13px;
    color: var(--ink-3);
    max-width: 320px;
    text-align: center;
  }
  .boot-retry {
    margin-top: 6px;
    padding: 8px 18px;
    border: 1px solid var(--line-strong);
    border-radius: 8px;
    background: var(--panel);
    color: var(--ink);
    font-size: 13px;
    font-weight: 500;
    cursor: pointer;
  }
  .boot-retry:hover {
    background: var(--sunken);
  }
  .banner {
    padding: 7px 20px;
    background: var(--warn-soft);
    color: var(--warn);
    font-size: 12.5px;
    font-weight: 500;
    border-bottom: 1px solid color-mix(in srgb, var(--warn) 25%, transparent);
  }
  .content {
    flex: 1;
    min-width: 0;
    min-height: 0;
    display: flex;
    background: var(--canvas);
  }
  .split {
    display: flex;
    flex: 1;
    min-width: 0;
  }
  .main {
    flex: 1;
    display: flex;
    min-width: 0;
  }
  .placeholder {
    margin: auto;
    color: var(--ink-3);
    font-size: 14px;
  }
  .toast {
    position: fixed;
    bottom: 24px;
    left: 50%;
    transform: translateX(-50%);
    /* Inverse of the theme so the toast stands out: --ink/--panel both flip with the theme. */
    background: var(--ink);
    color: var(--panel);
    padding: 10px 18px;
    border-radius: 8px;
    box-shadow: var(--shadow-pop);
    font-size: 13px;
    font-weight: 500;
    z-index: 50;
  }
  .toast.err {
    background: var(--danger);
    color: #fff;
  }
</style>
