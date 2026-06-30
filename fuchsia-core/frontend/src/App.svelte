<script lang="ts">
  import { api } from "./lib/api";
  import { activeProvider } from "./lib/auth-registry.svelte";
  import { credentialsVersion } from "./lib/auth-state.svelte";
  import { uiPlugins, activeLogsProvider } from "./lib/plugins.svelte";
  import { isLinkView } from "./lib/plugin-view";
  import { prune, pushSample } from "./lib/history.svelte";
  import { settings } from "./lib/settings.svelte";
  import { nav, parseHash, buildHash } from "./lib/route.svelte";
  import type { ClusterOverview, ConfigEntry, Identity, JobDetail, JobSummary, TaskManager } from "./lib/types";
  import Sidebar from "./components/sidebar/Sidebar.svelte";
  import RenderView from "./components/common/RenderView.svelte";
  import Spinner from "./components/common/Spinner.svelte";
  import JobList from "./components/job/JobList.svelte";
  import JobDetailView from "./components/job/JobDetail.svelte";
  import OverviewView from "./components/views/OverviewView.svelte";
  import TaskManagersView from "./components/views/TaskManagersView.svelte";
  import JobManagerView from "./components/views/JobManagerView.svelte";
  import LogsView from "./components/views/LogsView.svelte";
  import PluginsView from "./components/views/PluginsView.svelte";

  let current = $state<Identity | null>(null);
  // Initial view comes from the URL hash so deep links open the right place.
  const initialRoute = parseHash();
  nav.tab = initialRoute.tab;
  // A built-in section ("overview"/"jobs"/…) or a plugin's id.
  let section = $state<string>(initialRoute.section);
  const plugins = $derived(uiPlugins(current));
  const activePlugin = $derived(plugins.find((p) => p.id === section) ?? null);

  let overview = $state<ClusterOverview | null>(null);
  let jobs = $state<JobSummary[]>([]);
  let selectedId = $state<string | null>(initialRoute.job);
  let detail = $state<JobDetail | null>(null);
  let tms = $state<TaskManager[]>([]);
  let config = $state<ConfigEntry[]>([]);

  let now = $state(Date.now());
  let pollTick = $state(0);
  let error = $state<string | null>(null);
  let toast = $state<{ msg: string; ok: boolean } | null>(null);
  let toastTimer: ReturnType<typeof setTimeout> | undefined;

  // layout
  let navCollapsed = $state(false);
  let railWidth = $state(312);
  let railCollapsed = $state(false);
  let railDrag: { startX: number; startW: number } | null = null;

  // Non-reactive sequencing guards: drop stale/overlapping responses so a slow poll can't overwrite
  // fresh data or paint a stale user.
  let clusterGen = 0;
  let detailGen = 0;
  let clusterBusy = false;
  let detailBusy = false;
  let detailJid = ""; // the job whose detail is shown/loading

  async function bootstrap() {
    try {
      current = await activeProvider().currentIdentity();
      error = null;
    } catch {
      error = "Couldn't reach the cluster. Is the Flink JobManager running?";
    }
  }

  async function refreshCluster(id: Identity) {
    if (clusterBusy) return;
    clusterBusy = true;
    const gen = ++clusterGen;
    try {
      const [ov, t, c, list] = await Promise.all([
        api.overview(id),
        api.taskManagers(id),
        api.jmConfig(id),
        api.jobs(id),
      ]);
      if (gen !== clusterGen || current?.user !== id.user) return; // stale or user changed
      overview = ov;
      tms = t;
      config = c;
      jobs = list;
      if (!list.some((j) => j.id === selectedId)) {
        const running = list.filter((j) => j.status === "RUNNING");
        selectedId = running[0]?.id ?? list[0]?.id ?? null;
      }
      error = null;
    } catch {
      if (current) error = "Lost connection to the cluster — retrying…";
    } finally {
      clusterBusy = false;
    }
  }

  async function refreshDetail(id: Identity, jid: string, force = false) {
    // Background polls don't overlap, but a job switch forces through so the click loads immediately
    // instead of waiting out an in-flight poll.
    if (detailBusy && !force) return;
    detailBusy = true;
    const gen = ++detailGen;
    try {
      const d = await api.job(id, jid);
      if (gen !== detailGen || selectedId !== jid || current?.user !== id.user) return;
      detail = d;
      if (d) {
        const active = new Set<string>(["global"]);
        pushSample("global", d.recordsPerSec);
        for (const v of d.vertices) {
          const k = `vtx:${d.id}:${v.id}`;
          pushSample(k, v.recordsOutPerSec);
          active.add(k);
        }
        prune(active);
      }
    } catch {
      /* keep last-good detail; the cluster handler surfaces the banner */
    } finally {
      detailBusy = false;
    }
  }

  $effect(() => {
    credentialsVersion(); // re-resolve identity when a token is entered / cleared
    bootstrap();
  });

  // Cluster poll — re-runs when the user changes and each tick. Doesn't read selectedId, so selecting
  // a job won't re-fetch the whole cluster.
  $effect(() => {
    pollTick;
    const id = current;
    if (id) refreshCluster(id);
  });

  $effect(() => {
    pollTick;
    const id = current;
    const jid = selectedId;
    if (!id || !jid) {
      detail = null;
      detailJid = "";
      return;
    }
    if (jid !== detailJid) {
      // Switched jobs: drop the old detail so the view shows "Loading" in sync with the selection,
      // and fetch immediately instead of waiting for a poll.
      detail = null;
      detailJid = jid;
      refreshDetail(id, jid, true);
    } else {
      refreshDetail(id, jid, false);
    }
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

  // Deep-link sync. Reflect the view in the hash — replaceState avoids history spam and fires no
  // hashchange event, so there's no feedback loop with the listener below.
  $effect(() => {
    const h = buildHash(section, selectedId, nav.tab);
    if (location.hash !== h) history.replaceState(history.state, "", h);
  });
  // …and follow the URL back: back/forward or a pasted link.
  $effect(() => {
    const onHash = () => {
      const r = parseHash();
      section = r.section;
      selectedId = r.job;
      nav.tab = r.tab;
    };
    addEventListener("hashchange", onHash);
    return () => removeEventListener("hashchange", onHash);
  });

  // Apply + persist theme.
  $effect(() => {
    document.documentElement.dataset.theme = settings.dark ? "dark" : "light";
    try {
      localStorage.setItem("fuchsia-theme", settings.dark ? "dark" : "light");
    } catch {
      /* ignore */
    }
  });

  // Apply + persist UI scale. `zoom` scales the whole app uniformly; the DAG and rail resizer divide
  // pointer deltas by it to keep drag math 1:1.
  $effect(() => {
    document.documentElement.style.setProperty("zoom", String(settings.scale));
    try {
      localStorage.setItem("fuchsia-scale", String(settings.scale));
    } catch {
      /* ignore */
    }
  });

  function onKey(e: KeyboardEvent) {
    const t = e.target as HTMLElement | null;
    if (t && /^(INPUT|SELECT|TEXTAREA)$/.test(t.tagName)) return;
    if (section !== "jobs" || jobs.length === 0) return;
    const down = e.key === "j" || e.key === "ArrowDown";
    const up = e.key === "k" || e.key === "ArrowUp";
    if (!down && !up) return;
    e.preventDefault();
    const i = Math.max(0, jobs.findIndex((x) => x.id === selectedId));
    selectedId = jobs[Math.min(jobs.length - 1, Math.max(0, i + (down ? 1 : -1)))].id;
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

  function railDown(e: PointerEvent) {
    railDrag = { startX: e.clientX, startW: railWidth };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  }
  function railMove(e: PointerEvent) {
    if (!railDrag) return;
    // `/ settings.scale` converts the zoomed cursor delta back to layout px so the divider tracks the cursor.
    railWidth = Math.min(560, Math.max(220, railDrag.startW + (e.clientX - railDrag.startX) / settings.scale));
  }
  function railUp() {
    railDrag = null;
  }
</script>

<svelte:window onkeydown={onKey} />

{#if !current}
  <div class="boot">
    <div class="boot-card">
      {#if error}
        <div class="boot-mark err"></div>
        <div class="boot-title">Can't reach the cluster</div>
        <div class="boot-sub">{error}</div>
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
      runningJobs={jobs.filter((j) => j.status === "RUNNING").length}
      plugins={plugins.map((p) => ({ id: p.id, label: p.label, icon: p.icon, external: isLinkView(p.view) }))}
      collapsed={navCollapsed}
      {current}
      {overview}
      onnav={(s) => {
        // A LinkView entry opens its URL in a new tab instead of switching sections. Logs may be
        // replaced by a provider; otherwise resolve the matched plugin's view.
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
      {#if error}
        <div class="banner" role="status">{error}</div>
      {/if}

      <div class="content">
        {#if section === "overview" && overview}
          <OverviewView {overview} {jobs} onopen={openJob} />
        {:else if section === "jobs"}
          <div class="split">
            {#if !railCollapsed}
              <div class="rail" style="width: {railWidth}px">
                <JobList {jobs} {selectedId} oncollapse={() => (railCollapsed = true)} onselect={(id) => (selectedId = id)} />
              </div>
              <div
                class="resizer"
                onpointerdown={railDown}
                onpointermove={railMove}
                onpointerup={railUp}
                onpointercancel={railUp}
                role="separator"
                aria-orientation="vertical"
                aria-label="Resize jobs list"
              ></div>
            {:else}
              <button class="rail-reopen" onclick={() => (railCollapsed = false)} title="Show jobs">
                <svg viewBox="0 0 16 16" width="15" height="15"><rect x="1.5" y="2" width="5" height="12" rx="1.2" /><rect x="8.5" y="2" width="6" height="12" rx="1.2" fill="none" stroke="currentColor" stroke-width="1.3" /></svg>
              </button>
            {/if}
            <main class="main">
              {#if detail}
                <JobDetailView job={detail} identity={current} {now} {onaction} />
              {:else if selectedId}
                <div class="placeholder"><Spinner label="Loading job…" /></div>
              {:else}
                <div class="placeholder">Select a job to inspect its dataflow.</div>
              {/if}
            </main>
          </div>
        {:else if section === "taskmanagers"}
          <TaskManagersView {tms} />
        {:else if section === "jobmanager" && overview}
          <JobManagerView {overview} {config} identity={current} />
        {:else if section === "logs"}
          {@const lp = activeLogsProvider()}
          {#if lp?.view && !isLinkView(lp.view)}
            <RenderView view={lp.view} identity={current} />
          {:else}
            <LogsView identity={current} />
          {/if}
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
    0%, 100% { opacity: 1; }
    50% { opacity: 0.4; }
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
  .rail {
    flex-shrink: 0;
    min-width: 0;
    display: flex;
  }
  .resizer {
    width: 6px;
    flex-shrink: 0;
    cursor: col-resize;
    background: transparent;
    border-right: 1px solid var(--line);
  }
  .resizer:hover {
    border-right-color: var(--accent);
  }
  .rail-reopen {
    width: 34px;
    flex-shrink: 0;
    border: none;
    border-right: 1px solid var(--line);
    background: var(--panel);
    color: var(--ink-3);
    cursor: pointer;
    display: grid;
    place-items: center;
  }
  .rail-reopen:hover {
    color: var(--accent);
    background: var(--sunken);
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
    /* Inverse of the theme (dark toast in light mode, light toast in dark mode) so text stays
       readable — var(--ink) flips with the theme, and the text uses the opposite surface. */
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
