<div align="center">

<img src="docs/logo.png" alt="" width="132">

# Flink Fuchsia

[![Build](https://github.com/TheSeems/flink-fuchsia/actions/workflows/ci.yml/badge.svg)](https://github.com/TheSeems/flink-fuchsia/actions/workflows/ci.yml)
[![Frontend](https://github.com/TheSeems/flink-fuchsia/actions/workflows/frontend.yml/badge.svg)](https://github.com/TheSeems/flink-fuchsia/actions/workflows/frontend.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

</div>

**The Apache Flink dashboard, reskinned and extensible** — shipped as drop-in JARs, no Flink fork
required.

![Live job graph](docs/screenshots/job-dag.png)

A refreshed Svelte UI over Flink's own REST API, plus three extension seams: pluggable
authorization, your own dashboard sections, and your own endpoints. Drop the jar into a cluster's
`lib/` and it installs a handler into the JobManager's existing Netty REST pipeline — nothing in
Flink is patched, and allowed traffic is forwarded to Flink's REST API unchanged.

## Highlights

- **Modern UI** — a Svelte dashboard with live job-graph load coloring, light and dark themes.
- **Pluggable authorization** — the gap Flink leaves open. Per-operation permissions (view / logs /
  cancel / stop / savepoint / rescale / submit / admin) enforced at the gate, wired to LDAP,
  OIDC/JWT, a session cookie or OPA through one dependency-free interface. Token auth out of the box.
- **Extensible UI** — add dashboard sections at runtime from your own jar, no SPA rebuild.
- **Extensible backend** — serve your own endpoints on the JobManager's REST port.
- **No fork, no sidecar** — registers via Flink's `InboundChannelHandlerFactory` SPI. Just JARs in `lib/`.
- **Lightweight** — Flink provides Netty/Jackson, so the jar stays ~260 KB.

## Screenshots

| Cluster overview                                                                    | Task Managers                                                                                    |
|-------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------|
| [![Cluster overview](docs/screenshots/overview.png)](docs/screenshots/overview.png) | [![Task Managers](docs/screenshots/taskmanagers.png)](docs/screenshots/taskmanagers.png)         |
| **Job Manager**                                                                     | **Job graph (dark theme)**                                                                       |
| [![Job Manager](docs/screenshots/jobmanager.png)](docs/screenshots/jobmanager.png)  | [![Job graph, dark theme](docs/screenshots/job-dag-dark.png)](docs/screenshots/job-dag-dark.png) |

The job graph shades each operator by live load: neutral (white/black corresponding to the theme) when healthy, reddening as it gets busy, gray
under backpressure.

## Try it

A cluster, the dashboard and a demo job in one container:

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia-demo
```

Open <http://localhost:8081>; add `-e FUCHSIA_AUTH=token` to see the authorization gate instead of the
wide-open demo default. For a real cluster, `ghcr.io/theseems/flink-fuchsia` is the official
`flink` image with Fuchsia in `lib/` — same entrypoint and commands:

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia jobmanager
```

Both are built from [`docker/`](docker/README.md).

## Quick start

Requirements: JDK 21 (toolchain), Node 18+, an Apache Flink 1.20.x cluster.

```bash
./gradlew jar   # builds and packs the SPA too

cp flink-fuchsia-core/build/libs/flink-fuchsia-core-*.jar "$FLINK_HOME/lib/"
"$FLINK_HOME/bin/stop-cluster.sh" && "$FLINK_HOME/bin/start-cluster.sh"
```

Open the JobManager REST port (default `:8081`). Anonymous access is read-only; the built-in token
authorizer logs a security token at startup — paste it into the account menu to unlock admin.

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

Three extension seams, all shipped as a jar in `lib/`: **authorization** (`FuchsiaAuthorizer`),
**dashboard sections** (`FuchsiaServerPlugin` — your assets, served at runtime, no SPA rebuild), and
**endpoints** (your own HTTP on the JobManager's REST port). A whole new section is this much:

```js
window.Fuchsia.registerPlugin({
  id: "example", label: "Example", icon: "plugin", order: 10,
  view: { src: new URL("index.html", import.meta.url).href },
});
```

Step-by-step recipes for each seam: **[docs/plugins.md](docs/plugins.md)**.

## License

[MIT](LICENSE).
