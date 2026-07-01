import { defineConfig } from "vite";
import { svelte } from "@sveltejs/vite-plugin-svelte";
import { resolve } from "node:path";

// The SPA is served from the embedded HTTP server inside the JobManager JVM.
// Build straight into this module's resources (web/) so the jar packs the assets.
export default defineConfig({
  plugins: [svelte()],
  base: "./",
  resolve: {
    alias: {
      // `$lib` = the host's shared plugin API; `@default-auth` = the bundled default-auth plugin's UI
      // (which lives in its own Gradle module, alongside the plugin's backend). Other plugins resolve
      // the same way, so a module can ship both halves.
      $lib: resolve(__dirname, "src/lib"),
      "@default-auth": resolve(__dirname, "../../plugins/flink-fuchsia-default-auth/ui"),
    },
  },
  build: {
    outDir: resolve(__dirname, "../src/main/resources/web"),
    emptyOutDir: true,
    target: "es2020",
  },
  server: {
    port: 5173,
    // Allow importing plugin UI that lives outside frontend/ (under <repo>/plugins/*/ui).
    fs: { allow: [resolve(__dirname, "../..")] },
    proxy: {
      // During `npm run dev`, Vite serves the SPA with HMR and forwards every API call
      // to the running cluster's Fuchsia gate (Flink's REST port). These are the Flink-shape
      // roots api.ts talks to — everything else (index.html, /src/*, /@vite) stays local.
      ...Object.fromEntries(
        ["/fuchsia", "/overview", "/jobs", "/jobmanager", "/taskmanagers"].map((p) => [
          p,
          { target: "http://taxi-agiotage-jobmanager-testing-58.vla.yp-c.yandex.net", changeOrigin: true },
        ]),
      ),
    },
  },
});
