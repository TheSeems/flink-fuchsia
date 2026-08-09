# Container images

Both build with the repo root as context.

| Directory                                    | Image                                 | What it is                                                                              |
|----------------------------------------------|---------------------------------------|-------------------------------------------------------------------------------------------|
| [`flink-fuchsia/`](flink-fuchsia/Dockerfile) | `ghcr.io/theseems/flink-fuchsia`      | The official `flink` image + the Fuchsia jar in `lib/`. Drop-in: same entrypoint, commands and config handling. |
| [`demo/`](demo/Dockerfile)                   | `ghcr.io/theseems/flink-fuchsia-demo` | That image plus a JobManager + TaskManager in one container and an auto-submitted demo job. |

## Demo

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia-demo
```

Open <http://localhost:8081>: a ~33-vertex job is already running, with one operator deliberately
burning CPU so the graph shows live busy/backpressure coloring. Authorization is wide open.

For the RBAC gate instead, `-e FUCHSIA_AUTH=token`: anonymous access becomes read-only and the
startup banner prints the admin token to paste into the account menu. From a detached container:
`docker logs <container> | sed -n 's/.*Security token: *//p' | head -1`.

| Env var                    | Default | Effect                                                                                        |
|----------------------------|---------|-------------------------------------------------------------------------------------------------|
| `FUCHSIA_AUTH`             | `open`  | `open` = unrestricted authorizer, everyone is an admin. `token` = built-in token auth.           |
| `FUCHSIA_DEMO_JOB`         | `true`  | Auto-submit the demo topology.                                                                   |
| `FUCHSIA_DEMO_PARALLELISM` | `2`     | Parallelism for that job.                                                                        |
| `FUCHSIA_EXAMPLE_PLUGIN`   | `true`  | Load `examples/flink-fuchsia-plugin-example` — adds an "Example" section via the UI-plugin seam. |
| `FUCHSIA_TASK_SLOTS`       | `4`     | TaskManager slots.                                                                               |
| `FUCHSIA_TM_MEMORY`        | `2048m` | TaskManager process memory.                                                                      |
| `FUCHSIA_JM_MEMORY`        | `1600m` | JobManager process memory.                                                                       |
| `FLINK_PROPERTIES`         | –       | Extra Flink config, `key: value` per line, as in the official Flink image.                       |

## flink-fuchsia

Behaves exactly like the official `flink` image — `FLINK_PROPERTIES`, `standalone-job`,
`history-server`, mounted `conf/` and existing compose/k8s manifests all keep working:

```bash
docker run --rm -p 8081:8081 ghcr.io/theseems/flink-fuchsia:1.20 jobmanager
docker run --rm ghcr.io/theseems/flink-fuchsia:1.20 taskmanager
```

It ships the built-in token authorizer (anonymous read-only; the JobManager log prints a per-session
admin token) — put your own `FuchsiaAuthorizer` jar in `lib/` to replace it.

## Building

```bash
docker build -f docker/flink-fuchsia/Dockerfile -t flink-fuchsia:1.20 .
docker build -f docker/demo/Dockerfile --build-arg BASE_IMAGE=flink-fuchsia:1.20 -t flink-fuchsia:demo .
```

Other Flink patch releases: `--build-arg FLINK_IMAGE=flink:1.20.2-scala_2.12-java17
--build-arg FLINK_VERSION=1.20.2`. A Flink line that needs different wiring gets its own directory
next to `flink-fuchsia/`.

`podman` works the same, except it ignores `HEALTHCHECK` unless you pass `--format docker`.

## Submitting your own job

Use the **Submit Job** page in the UI, or `docker exec <container> /opt/flink/bin/flink run -d job.jar`.
The CLI can't attach a token, so under `FUCHSIA_AUTH=token` it's denied — upload with
`curl -H "X-Fuchsia-Token: $TOKEN" -F jarfile=@job.jar http://localhost:8081/jars/upload` instead.
