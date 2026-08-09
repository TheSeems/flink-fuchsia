# Writing a plugin

Fuchsia has **three extension seams**: authorization, dashboard sections, and endpoints. Pick the
one(s) you need — a single jar can use several. Plugin jars are dropped into Flink's `lib/` next to
the Fuchsia jar; nothing is rebuilt and the cluster only needs a restart.

Templates: `plugins/flink-fuchsia-plugin-auth-unrestricted` (authorization),
`examples/flink-fuchsia-plugin-example` (dashboard section + endpoints).

## Seam 1 — Authorization (`FuchsiaAuthorizer`)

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
   takes precedence over the bundled token auth.

## Seam 2 — Dashboard sections (`FuchsiaServerPlugin`)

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
   `lib/`.

## Seam 3 — Endpoints (`FuchsiaServerPlugin.endpoints`)

Serve your own HTTP on the JobManager's REST port — a `/login` that issues a token, a webhook, an
export. Override `endpoints(PluginContext)` on the same `FuchsiaServerPlugin` and return
`me.theseems.fuchsia.api.http.Endpoint`s: each declares `matches(Request)` and `handle(...)`, the
Spring-controller shape the host's own endpoints use. `PluginContext` hands you the active
`authorizer`, cluster info, and the Flink `Configuration`.

Endpoints run on Flink's Netty event loop, so the same non-blocking contract as Seam 1 applies.

## First-party frontend modules

Pieces that ship inside the core bundle (like the default token-auth UI) are not a public seam: they
live as TS/Svelte under `flink-fuchsia-web/frontend/src/builtin/<name>/` and are imported at SPA build
time (see `src/builtin/default-auth` imported in `main.ts`). Auth UIs register through
`registerAuthPlugin` (`src/lib/auth-registry.svelte.ts`) and contribute the account-menu control
(token prompt / sign-out). Third-party auth UIs should use Seam 2 instead — no SPA rebuild.
