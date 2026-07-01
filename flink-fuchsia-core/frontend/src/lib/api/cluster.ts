// Cluster-scoped reads: the /fuchsia identity surface, cluster overview, JM config, and task managers.
import { get } from "./http";
import type { ClusterInfo, ClusterOverview, ConfigEntry, Identity, PluginInfo, TaskManager } from "../types";

// The cluster name shown in the UI comes from jobmanager.rpc.address; fetch it once, lazily.
let clusterName = "Apache Flink";
let clusterNameLoaded = false;
async function ensureClusterName(user?: string) {
  if (clusterNameLoaded) return;
  clusterNameLoaded = true;
  try {
    const cfg = await get<ConfigEntry[]>("/jobmanager/config", user);
    const addr = cfg.find((c) => c.key === "jobmanager.rpc.address")?.value;
    if (addr) clusterName = addr;
  } catch {
    clusterNameLoaded = false; // allow a retry on the next poll
  }
}

/** The authenticated identity (from cookie/token via the authorizer). Always available. */
export async function me(): Promise<Identity> {
  return get("/fuchsia/me");
}
/** Runtime host/leader identity, resolved by the Fuchsia server inside the leading JobManager. */
export async function cluster(id: Identity): Promise<ClusterInfo> {
  return get("/fuchsia/cluster", id.user);
}
/** Active backend authorizer + loaded server plugins (+ UI module URLs) for the Plugins page. */
export async function plugins(id: Identity): Promise<{ authorizer: string; plugins: PluginInfo[]; modules: string[] }> {
  return get("/fuchsia/plugins", id.user);
}

export async function overview(id: Identity): Promise<ClusterOverview> {
  const [o] = await Promise.all([get<any>("/overview", id.user), ensureClusterName(id.user)]);
  return {
    clusterName,
    flinkVersion: o["flink-version"],
    taskManagers: o.taskmanagers,
    slotsTotal: o["slots-total"],
    slotsAvailable: o["slots-available"],
    jobsRunning: o["jobs-running"],
    jobsFinished: o["jobs-finished"],
    jobsFailed: o["jobs-failed"],
    jobsCanceled: o["jobs-cancelled"],
  };
}

export async function jmConfig(id: Identity): Promise<ConfigEntry[]> {
  const c = await get<ConfigEntry[]>("/jobmanager/config", id.user);
  return [...c].sort((a, b) => a.key.localeCompare(b.key));
}

export async function taskManagers(id: Identity): Promise<TaskManager[]> {
  const d = await get<any>("/taskmanagers", id.user);
  return await Promise.all(
    (d.taskmanagers ?? []).map(async (tm: any): Promise<TaskManager> => {
      const heapMaxMb = Math.round(
        ((tm.memoryConfiguration?.taskHeap ?? 0) + (tm.memoryConfiguration?.frameworkHeap ?? 0)) / (1024 * 1024),
      );
      let heapUsedMb = 0;
      try {
        const hm = await get<any[]>(`/taskmanagers/${tm.id}/metrics?get=Status.JVM.Memory.Heap.Used`, id.user);
        heapUsedMb = Math.round((parseFloat(hm[0]?.value) || 0) / (1024 * 1024));
      } catch {
        /* leave 0 */
      }
      return {
        id: tm.id,
        host: String(tm.id).split(":")[0],
        slotsTotal: tm.slotsNumber,
        slotsFree: tm.freeSlots,
        cpuCores: Math.round(tm.hardware?.cpuCores ?? 0),
        heapUsedMb,
        heapMaxMb,
        status: "RUNNING",
      };
    }),
  );
}
