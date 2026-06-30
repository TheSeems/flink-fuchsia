// Adapter over Flink's own REST API (gated by Fuchsia's authorization handler at the same origin) plus
// the tiny /fuchsia identity surface. All Flink-shape coupling lives in ./api/*; components consume our
// stable types via this one `api` facade. The acting persona is sent as X-Fuchsia-User so the server
// enforces RBAC. Split by concern: http (plumbing), normalize, cluster, jobs, logs, actions.
import { me, cluster, plugins, overview, jmConfig, taskManagers } from "./api/cluster";
import { jobs, job, vertexSubtasks, vertexWatermark, jobExceptions, jobCheckpoints, jobConfig } from "./api/jobs";
import { logSources, logFiles, logContent } from "./api/logs";
import { action, jobRescalable } from "./api/actions";

export type { ActionResult } from "./api/actions";

export const api = {
  // identity + cluster
  me,
  cluster,
  plugins,
  overview,
  jmConfig,
  taskManagers,
  // jobs
  jobs,
  job,
  vertexSubtasks,
  vertexWatermark,
  jobExceptions,
  jobCheckpoints,
  jobConfig,
  // logs
  logSources,
  logFiles,
  logContent,
  // actions
  action,
  jobRescalable,
};
