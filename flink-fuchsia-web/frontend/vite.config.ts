import { defineConfig } from "vite";
import { svelte } from "@sveltejs/vite-plugin-svelte";
import { resolve } from "node:path";

// Build into this module's resources (web/) so the jar packs the SPA.
export default defineConfig({
  plugins: [svelte()],
  base: "./",
  resolve: {
    alias: {
      // `$lib` = the host's shared plugin API; `@default-auth` = the bundled default-auth plugin's UI,
      // which lives in its own Gradle module alongside the plugin's backend.
      $lib: resolve(__dirname, "src/lib"),
      "@default-auth": resolve(__dirname, "../../plugins/flink-fuchsia-plugin-default-auth/ui"),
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
      // In dev, forward the Flink-shape API roots to the running cluster's gate; everything else
      // (index.html, /src/*, /@vite) stays local.
      ...Object.fromEntries(
        ["/fuchsia", "/overview", "/jobs", "/jars", "/jobmanager", "/taskmanagers"].map((p) => [
          p,
          // Local cluster by default
          { target: "http://localhost:8081", changeOrigin: true },
        ]),
      ),
    },
  },
});
