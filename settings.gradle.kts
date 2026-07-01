plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "fuchsia"

// The flink- prefix makes the jars recognizable in a cluster's lib/.
//   flink-fuchsia-api  — dependency-free plugin API.
//   flink-fuchsia-web  — the Svelte SPA as a resources jar.
//   flink-fuchsia-core — the gate; bundles the SPA + default-auth into the deployable UI jar.
//   plugins/*          — drop-in plugin jars (default-auth bundled into core; the rest standalone).
include(":flink-fuchsia-api", ":flink-fuchsia-web", ":flink-fuchsia-core")
include(
    ":plugins:flink-fuchsia-plugin-default-auth",
    ":plugins:flink-fuchsia-plugin-auth-unrestricted",
    ":plugins:flink-fuchsia-plugin-example",
)

// Git-ignored internal plugins under internal/: auto-included when present, a no-op for clean checkouts.
file("internal").listFiles()?.sortedBy { it.name }?.forEach { dir ->
    if (dir.isDirectory && File(dir, "build.gradle.kts").exists()) {
        include(":internal:${dir.name}")
    }
}
