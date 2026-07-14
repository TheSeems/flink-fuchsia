plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "fuchsia"

// The flink- prefix makes the jars recognizable in a cluster's lib/.
//   flink-fuchsia-api  — the plugin API.
//   flink-fuchsia-web  — the Svelte SPA as a resources jar.
//   flink-fuchsia-core — the gate + built-in plugins (token auth, Submit Job); the deployable UI jar.
//   plugins/*          — standalone drop-in plugin jars, released alongside core.
//   examples/*         — reference code, never released.
include(":flink-fuchsia-api", ":flink-fuchsia-web", ":flink-fuchsia-core")
include(":plugins:flink-fuchsia-plugin-auth-unrestricted")
include(":examples:flink-fuchsia-plugin-example")

// Git-ignored internal plugins under internal/: auto-included when present, a no-op for clean checkouts.
file("internal").listFiles()?.sortedBy { it.name }?.forEach { dir ->
    if (dir.isDirectory && File(dir, "build.gradle.kts").exists()) {
        include(":internal:${dir.name}")
    }
}
