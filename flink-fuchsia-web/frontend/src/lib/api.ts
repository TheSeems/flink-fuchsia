// Facade over Flink's REST API (gated by Fuchsia at the same origin) + the /fuchsia identity surface.
// Flink-shape coupling lives in ./api/*; components consume stable types through this one `api` object.
import { me, cluster, plugins, overview, jmConfig, taskManagers } from "./api/cluster";
import {
  jobs,
  job,
  vertexSubtasks,
  vertexWatermark,
  jobExceptions,
  jobCheckpoints,
  jobCheckpointConfig,
  jobCheckpointDetail,
  jobConfig,
} from "./api/jobs";
import { logSources, logFiles, logContent } from "./api/logs";
import { action, jobRescalable } from "./api/actions";

export type { ActionResult } from "./api/actions";

export const api = {
  me,
  cluster,
  plugins,
  overview,
  jmConfig,
  taskManagers,
  jobs,
  job,
  vertexSubtasks,
  vertexWatermark,
  jobExceptions,
  jobCheckpoints,
  jobCheckpointConfig,
  jobCheckpointDetail,
  jobConfig,
  logSources,
  logFiles,
  logContent,
  action,
  jobRescalable,
};
