# AGENTS.md

Guidance for AI coding agents (and humans) working in this repository. Keep it current when the
architecture changes.

## What Fuchsia is

Fuchsia is a **no-fork reskin of the Apache Flink web dashboard, extensible in both the UI and the
backend**. It ships as a small set of JARs you drop into a Flink cluster's `lib/` directory — no Flink
patch, no separate service. On startup it installs a handler into the JobManager's existing Netty
REST pipeline that:

1. **Gates** every request through a pluggable `FuchsiaAuthorizer` (authenticate → authorize), and
2. **Serves** a modern Svelte single-page app plus a few `/fuchsia/*` endpoints, while
3. **Forwarding** allowed requests to Flink's own REST API unchanged — so the full Flink API stays
   available behind whatever auth you plug in.

Three extension seams carry the pitch (see [Writing a plugin](#writing-a-plugin)): authorization
first — RBAC is the gap Flink leaves open — then runtime UI sections and your own endpoints.

## Repository layout

```
flink-fuchsia-api/        The plugin API (authorizers + server plugins/endpoints). Plugin authors compile
                    against ONLY this. Flink is compileOnly and surfaces only in the server-plugin
                    types (PluginContext, ClusterInfo); no Netty. Package root: me.theseems.fuchsia.api
                    (subpackages: http, plugin, security, operation)
flink-fuchsia-web/        The Svelte 5 SPA (Vite). Built into a resources jar (assets under web/); keeps
  frontend/         the Node/Vite toolchain out of the Java modules. core bundles this jar.
flink-fuchsia-core/       The gate + endpoints + the built-in token auth (server/builtin) — the deployable
                    UI jar (bundles the SPA). Package: me.theseems.fuchsia.{bootstrap,server}
                    The default-auth UI lives at flink-fuchsia-web/frontend/src/builtin/default-auth.
plugins/
  flink-fuchsia-plugin-auth-unrestricted/  Standalone authorizer granting full access — drop in lib/ to bypass auth.
examples/
  flink-fuchsia-plugin-example/            Reference runtime-loaded UI plugin, no SPA rebuild. Never released.
  complex-topology-job/                    Demo Flink job (~33 vertices, CPU hotspot) to exercise the DAG
                                           visualizer's busy/backpressure coloring. Submit via bin/flink run.
docker/                                    Images, built with the repo root as context.
  flink-fuchsia/                           Official flink image + the Fuchsia jar in lib/; stock entrypoint.
  demo/                                    FROM the above + demo job + entrypoint.sh (JM+TM in one container).
```

Gradle multi-module; see `settings.gradle.kts`. Group `me.theseems`; the shared version lives in
`gradle/libs.versions.toml`.

## Commands

All from the repo root unless noted.

```bash
# Build every module jar (the core fat-jar bundles :flink-fuchsia-api + :flink-fuchsia-web).
# The Svelte SPA is built automatically (:flink-fuchsia-web's buildFrontend → processResources) and packed into the jar.
./gradlew jar
#   → flink-fuchsia-core/build/libs/flink-fuchsia-core-<version>.jar  (the deployable UI jar)
#   → plugins/*/build/libs/*.jar                              (standalone drop-in plugins)

# Frontend-only dev loop (hot reload). Vite serves on :5173 and proxies API calls to a running
# cluster's Fuchsia gate on :8081 — no jar rebuild needed for UI work.
cd flink-fuchsia-web/frontend && npm install && npm run dev

# Type-check the frontend.
cd flink-fuchsia-web/frontend && npm run check

# If you already ran `npm run build` and only want to repackage, skip the npm steps:
./gradlew jar -x buildFrontend -x npmInstall
```

**Deploy** (not automated here): copy `flink-fuchsia-core-*.jar` (plus any standalone plugin jars) into
`<flink>/lib/`, restart the cluster, and open the JobManager REST port (default `8081`).

## Architecture

- **Bootstrap.** `me.theseems.fuchsia.bootstrap.FuchsiaChannelHandlerFactory` implements Flink's
  `org.apache.flink.runtime.io.network.netty.InboundChannelHandlerFactory` SPI (registered via
  `META-INF/services`). Flink instantiates it during REST server setup and it inserts
  `FuchsiaGateHandler` into the Netty pipeline. No Flink code is modified.
- **The gate** (`server/AccessGate`, `server/OperationResolver`) normalizes each request into a
  `FlinkOperation` (an `OpType` + method/path/jobId), resolves the caller to a `Principal` via the
  active `FuchsiaAuthorizer`, and allows/denies. Allowed Flink-path requests are forwarded upstream;
  `/fuchsia/*` requests are answered by endpoints.
- **Endpoints** (`api.http.Endpoint`, implementations in `server/endpoints/*`) are Spring-controller-style: each class
  declares `matches(Request)` and `handle(...)`, wired in the composition root `FuchsiaComponents`.
  They serve the SPA (`StaticAssetsEndpoint`), identity (`MeEndpoint`), cluster info, and the plugin
  manifest + plugin assets (`PluginsEndpoint`, `PluginAssetEndpoint`).
- **Authorizer discovery.** `FuchsiaAuthorizer`s are found via `ServiceLoader`. A non-fallback
  authorizer wins; a `FallbackAuthorizer` (the bundled token auth) is used only if it's the only one;
  if none, deny-all. The marker is checked without constructing the authorizer.
- **The SPA** (`flink-fuchsia-web/frontend`) talks to the gate over the same origin. It models Flink's REST
  shapes into stable internal types (`src/lib/api.ts`, `types.ts`) and is theme-able / plugin-able.

## Conventions

- **Backend:** Java targeting **release 11 bytecode** built with a **JDK 21 toolchain**. Lombok
  `@Value @Accessors(fluent = true)` for immutable DTOs. Flink (and its shaded Netty + Jackson) is
  `compileOnly` — provided by the cluster, never bundled; the jar stays small. Package root
  `me.theseems.fuchsia`. Third-party versions (Flink, Lombok, slf4j) are pinned in the
  `gradle/libs.versions.toml` catalog — reference them as `libs.*`, don't inline versions.
- **Frontend:** Svelte 5 (runes: `$state`/`$derived`/`$props`/`$effect`), TypeScript, Vite. Design
  tokens (colors, spacing, fonts) live in `src/app.css` as CSS custom properties — prefer them over
  hard-coded values. Fonts are latin-woff2 only to keep the bundle lean.
- Comment sparingly. Only add a comment when the *why* is non-obvious (a constraint, invariant,
  workaround, or external quirk); never restate *what* the code does. Keep them to a tight line.

## Writing a plugin

Fuchsia has **three independent extension seams**. Pick the one(s) you need; a single jar can use
several. All plugin jars are dropped into Flink's `lib/` next to the Fuchsia jar (the exception is the
built-in token auth, which lives in the core module). Use the existing modules as templates:
`examples/flink-fuchsia-plugin-example` (UI), `plugins/flink-fuchsia-plugin-auth-unrestricted` (auth).

### Seam 1 — Authorization (`FuchsiaAuthorizer`)

The most common extension: wire Fuchsia to your identity system (LDAP, OIDC/JWT, session cookie, OPA).

1. New Gradle module under `plugins/`; `compileOnly(project(":flink-fuchsia-api"))` — **only** the SPI.
   The authorizer types are dependency-free; you never need Flink on the classpath.
2. Implement `me.theseems.fuchsia.api.security.FuchsiaAuthorizer`:
   - `Principal authenticate(Map<String,String> headers, String path)` — headers are lower-cased and
     include `cookie` / `authorization`. Validate the credential and map it to a `Principal`
     (`user`, `displayName`, `roles`, `attributes`, `anonymous`); return `Principal.ANONYMOUS` if none.
   - `Decision authorize(Principal, FlinkOperation)` — return `Decision.ALLOW` or
     `Decision.deny("reason")` based on `operation.type()` (an `OpType`: `CANCEL_JOB`, `SUBMIT_JOB`,
     `ADMIN`, …) and the principal's roles/attributes.
   - **CONTRACT:** both run on Flink's Netty event loop — keep them **fast and non-blocking** (validate
     locally; refresh remote state in the background). Results are cached per connection.
3. Register it: `src/main/resources/META-INF/services/me.theseems.fuchsia.api.security.FuchsiaAuthorizer`
   containing your fully-qualified class name.
4. `./gradlew :plugins:your-auth:jar`, drop the jar in `lib/`. A non-fallback authorizer automatically
   takes precedence over the bundled token auth. (See `flink-fuchsia-plugin-auth-unrestricted` for the minimal shape.)

### Seam 2 — UI extension (`FuchsiaServerPlugin`)

Add a whole new section/page to the dashboard **without rebuilding the SPA** — your assets ship in your
jar and are loaded at runtime. Mirrors Jenkins' `/plugin/<name>/` model.

1. New module; `compileOnly(project(":flink-fuchsia-api"))` — the server-plugin SPI lives there too.
   Add `compileOnly(libs.flink.core)` only if you call `PluginContext.configuration()`.
2. Implement `me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin`: return a unique `id()`, an `assetRoot()`
   classpath dir (e.g. `"web-ext/<id>"`), and `frontendModules()` (e.g. `["plugin.js"]`). The host
   serves your assets at `/fuchsia/ext/<id>/` and advertises the modules in `/fuchsia/plugins`; the SPA
   imports each at startup. Optional `frontendStyles()` (e.g. `["style.css"]`) are linked into the host
   document *before* your modules run — scope selectors under a plugin-specific class; the host's CSS
   custom properties (design tokens) are usable but not yet a frozen contract.
3. Ship the assets under `src/main/resources/web-ext/<id>/`. The entry module registers a view via the
   global API — see `examples/flink-fuchsia-plugin-example/.../plugin.js`:
   ```js
   window.Fuchsia.registerPlugin({
     id: "example", label: "Example", icon: "plugin", order: 10,
     view: { src: new URL("index.html", import.meta.url).href }, // standalone page in a sandboxed iframe
   });
   ```
   A view can be a standalone HTML page (iframe, zero build step) or — if you build against the host —
   a mounted component.
4. Register via `META-INF/services/me.theseems.fuchsia.api.plugin.FuchsiaServerPlugin`. Build, drop in
   `lib/`. (Full reference: `examples/flink-fuchsia-plugin-example`.)

For dynamic server behaviour (e.g. a `/login` that issues a token), also override
`endpoints(PluginContext)` and return `Endpoint`s; `PluginContext` hands you the `authorizer`, cluster
info, and Flink `Configuration`.

### Seam 3 — Built-in frontend plugin / auth UI

Pieces that ship in the core bundle (like the default token-auth UI) live as TS/Svelte under
`flink-fuchsia-web/frontend/src/builtin/<name>/` and are imported at SPA build time (see
`src/builtin/default-auth` imported in `main.ts`). Auth UIs register through `registerAuthPlugin` (see
`src/lib/auth-registry.svelte.ts`) and contribute the account-menu control (token prompt / sign-out).
Use this only for first-party pieces; third parties should prefer Seam 2 (no SPA rebuild).

## Gotchas for agents

- **Don't read or grep git-ignored working directories.** A local Flink distribution or vendored Flink
  sources run to gigabytes and will blow up search results and context.
- `flink-fuchsia-web/src/main/resources/web/` is **generated** by the frontend build — never hand-edit it;
  it's git-ignored.
- Flink REST casing trap: `/jobs/overview` returns `tasks` with **lower-case** state keys
  (`{running: 66}`) while `/jobs/:id` vertices use **UPPER-CASE** (`{RUNNING: 2}`). `api.ts` normalizes
  both via `upperTasks`.
- The jar must stay dependency-light: Flink provides Netty/Jackson/slf4j at runtime — keep them
  `compileOnly`.
