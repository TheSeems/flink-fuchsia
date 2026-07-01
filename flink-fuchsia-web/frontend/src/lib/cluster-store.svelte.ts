// The cluster/job data layer: the polled cluster snapshot + selected job's detail, plus the refresh
// logic and its sequencing guards. App wires in identity/selection/poll-tick and reads the fields.
import { api } from "./api";
import { prune, pushSample } from "./history.svelte";
import type { ClusterOverview, ConfigEntry, Identity, JobDetail, JobSummary, TaskManager } from "./types";

interface ClusterStoreDeps {
  identity: () => Identity | null;
  selectedId: () => string | null;
  selectJob: (id: string | null) => void;
  tick: () => number;
}

export function createClusterStore(deps: ClusterStoreDeps) {
  let overview = $state<ClusterOverview | null>(null);
  let jobs = $state<JobSummary[]>([]);
  let detail = $state<JobDetail | null>(null);
  let tms = $state<TaskManager[]>([]);
  let config = $state<ConfigEntry[]>([]);
  let error = $state<string | null>(null);

  // Non-reactive sequencing guards: drop stale/overlapping responses so a slow poll can't overwrite
  // fresh data.
  let clusterGen = 0;
  let detailGen = 0;
  let clusterBusy = false;
  let detailBusy = false;
  let detailJid = ""; // job whose detail is shown/loading

  async function refreshCluster(id: Identity) {
    if (clusterBusy) return;
    clusterBusy = true;
    const gen = ++clusterGen;
    try {
      const [ov, t, c, list] = await Promise.all([api.overview(id), api.taskManagers(id), api.jmConfig(id), api.jobs(id)]);
      if (gen !== clusterGen || deps.identity()?.user !== id.user) return; // stale or user changed
      overview = ov;
      tms = t;
      config = c;
      jobs = list;
      if (!list.some((j) => j.id === deps.selectedId())) {
        const running = list.filter((j) => j.status === "RUNNING");
        deps.selectJob(running[0]?.id ?? list[0]?.id ?? null);
      }
      error = null;
    } catch {
      if (deps.identity()) error = "Lost connection to the cluster — retrying…";
    } finally {
      clusterBusy = false;
    }
  }

  async function refreshDetail(id: Identity, jid: string, force = false) {
    // Background polls don't overlap; a job switch forces through so the click loads immediately.
    if (detailBusy && !force) return;
    detailBusy = true;
    const gen = ++detailGen;
    try {
      const d = await api.job(id, jid);
      if (gen !== detailGen || deps.selectedId() !== jid || deps.identity()?.user !== id.user) return;
      detail = d;
      if (d) {
        // Metric keys still in use this tick; transient, not reactive state.
        // eslint-disable-next-line svelte/prefer-svelte-reactivity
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

  // Cluster poll — doesn't read selectedId, so selecting a job won't refetch the whole cluster.
  $effect(() => {
    deps.tick();
    const id = deps.identity();
    if (id) refreshCluster(id);
  });

  // Selected-job detail poll — tracks the selection so a switch reloads immediately.
  $effect(() => {
    deps.tick();
    const id = deps.identity();
    const jid = deps.selectedId();
    if (!id || !jid) {
      detail = null;
      detailJid = "";
      return;
    }
    if (jid !== detailJid) {
      // Switched jobs: drop old detail so the view shows "Loading", and fetch now not next poll.
      detail = null;
      detailJid = jid;
      refreshDetail(id, jid, true);
    } else {
      refreshDetail(id, jid, false);
    }
  });

  return {
    get overview() {
      return overview;
    },
    get jobs() {
      return jobs;
    },
    get detail() {
      return detail;
    },
    get tms() {
      return tms;
    },
    get config() {
      return config;
    },
    get error() {
      return error;
    },
    set error(v: string | null) {
      error = v;
    },
  };
}
