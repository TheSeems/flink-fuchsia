# Flink Fuchsia

[![Build](https://github.com/TheSeems/flink-fuchsia/actions/workflows/ci.yml/badge.svg)](https://github.com/TheSeems/flink-fuchsia/actions/workflows/ci.yml)

[![Frontend](https://github.com/TheSeems/flink-fuchsia/actions/workflows/frontend.yml/badge.svg)](https://github.com/TheSeems/flink-fuchsia/actions/workflows/frontend.yml)

A modern, **authorization-aware reskin of the Apache Flink web dashboard** — shipped as drop-in JARs,
no Flink fork required.

![Live job graph](docs/screenshots/job-dag.png)

Flink's built-in dashboard has no authentication or authorization: anyone who can reach the JobManager
REST port can cancel jobs, trigger savepoints, and read everything. Fuchsia closes that gap. Drop its
jar into a cluster's `lib/`, and on startup it installs a handler into the JobManager's existing Netty
REST pipeline that **gates every request through a pluggable authorizer**, serves a refreshed Svelte UI
that respects per-user permissions, and **forwards allowed traffic to Flink's own REST API unchanged**.

## Highlights

- **RBAC for Flink** — authentication + per-operation permissions (view / logs / cancel / stop /
  savepoint / rescale / submit / admin), enforced at the gate.
- **No fork, no sidecar** — registers via Flink's `InboundChannelHandlerFactory` SPI; nothing in Flink
  is patched. Just JARs in `lib/`.
- **Pluggable auth** — wire in LDAP, OIDC/JWT, a session cookie, or OPA by implementing one
  dependency-free interface. A token authorizer works out of the box.
- **Extensible UI** — add dashboard sections at runtime from your own jar, no SPA rebuild.
- **Lightweight** — Flink already provides Netty/Jackson, so the jar stays small (~260 KB).

## Screenshots

| Cluster overview                                                                    | Task Managers                                                                                    |
|-------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------|
| [![Cluster overview](docs/screenshots/overview.png)](docs/screenshots/overview.png) | [![Task Managers](docs/screenshots/taskmanagers.png)](docs/screenshots/taskmanagers.png)         |
| **Job Manager**                                                                     | **Job graph (dark theme)**                                                                       |
| [![Job Manager](docs/screenshots/jobmanager.png)](docs/screenshots/jobmanager.png)  | [![Job graph, dark theme](docs/screenshots/job-dag-dark.png)](docs/screenshots/job-dag-dark.png) |

The job graph shades each operator by live load — green flow when healthy, reddening as it gets busy,
graying under backpressure — and ships in both light and dark themes.

## Try it

One container with a Flink session cluster, the Fuchsia dashboard, and a demo job already running:

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia-demo
```

Open <http://localhost:8081>. Add `-e FUCHSIA_AUTH=token` to see the authorization gate instead of
the wide-open demo default (anonymous read-only, admin token printed at startup).

For a real cluster there's `ghcr.io/theseems/flink-fuchsia:1.20` — the official `flink` image with
Fuchsia already in `lib/`, same entrypoint and commands:

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia:1.20 jobmanager
```

Both are built from [`docker/`](docker/README.md).

## Quick start

Requirements: JDK 21 (toolchain), Node 18+ (for the bundled frontend build), an Apache Flink 1.20.x
cluster.

```bash
# Build the deployable UI jar (the Svelte SPA is built and packed automatically).
./gradlew jar
# → flink-fuchsia-core/build/libs/flink-fuchsia-core-0.1.1-SNAPSHOT.jar

# Deploy: copy the jar into your Flink distribution and restart.
cp flink-fuchsia-core/build/libs/flink-fuchsia-core-*.jar "$FLINK_HOME/lib/"
"$FLINK_HOME/bin/stop-cluster.sh" && "$FLINK_HOME/bin/start-cluster.sh"

# Open the JobManager REST port (default :8081). The default token authorizer logs a security
# token at startup; paste it via the account menu to unlock admin. Anonymous access is read-only.
```

Frontend-only development (hot reload against a running cluster):

```bash
cd flink-fuchsia-web/frontend && npm install && npm run dev   # Vite on :5173, proxies API to :8081
```

## How it works

```mermaid
flowchart TD
    B[Browser] --> JM["JobManager :8081<br/>(existing Netty REST pipeline)"]
    JM --> G{"FuchsiaGateHandler<br/>authenticate + authorize<br/>via FuchsiaAuthorizer"}
    G -->|denied| D["Blocked (403)"]
    G -->|"/fuchsia/*"| E["Fuchsia endpoints<br/>SPA · identity · plugins"]
    G -->|allowed Flink request| F["Flink's own REST API<br/>forwarded unchanged"]
```

| Module                                           | Role                                                                                                           |
|--------------------------------------------------|----------------------------------------------------------------------------------------------------------------|
| `flink-fuchsia-api`                              | Dependency-free plugin API (`FuchsiaAuthorizer` & friends).                                                    |
| `flink-fuchsia-web`                              | The Svelte SPA, built by Vite into a resources jar that core bundles.                                          |
| `flink-fuchsia-core`                             | The gate, endpoints, and built-in plugins (token auth + **Submit Job** UI) — the deployable jar (bundles the SPA). |
| `plugins/flink-fuchsia-plugin-auth-unrestricted` | Standalone authorizer that grants full access (bypass auth).                                                   |
| `examples/flink-fuchsia-plugin-example`          | Reference runtime-loaded UI plugin (not released).                                                             |
| `examples/complex-topology-job`                  | Demo Flink job (~33 vertices, CPU hotspot) to exercise the DAG visualizer (not released).                      |
| `docker/flink-fuchsia`                           | Image: the official `flink` image with Fuchsia in `lib/` (drop-in replacement).                                 |
| `docker/demo`                                    | Image: that one plus a one-container cluster and an auto-submitted demo job.                                    |

## Writing plugins

Three extension seams — custom **authorization**, runtime **UI extensions**, and built-in frontend
modules — are documented with step-by-step recipes in **[AGENTS.md](./AGENTS.md#writing-a-plugin)**.

## License

TODO: choose a license before any public release.
