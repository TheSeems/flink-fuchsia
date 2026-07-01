plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "fuchsia"

// Aggregator root. Modules (the flink- prefix makes the jars recognizable in a cluster's lib/):
//   flink-fuchsia-spi   — the dependency-free plugin API (FuchsiaAuthorizer & friends) plugin authors compile against.
//   flink-fuchsia-web   — the Svelte SPA, built by Vite into a resources jar; keeps the Node toolchain out of the Java modules.
//   flink-fuchsia-core  — the gate (Netty handler + endpoints); bundles the SPA + default-auth into the deployable UI jar.
//   plugins/*           — drop-in plugin jars, each its own module:
//                     flink-fuchsia-default-auth      (token authorizer + its UI; bundled into the core jar by default)
//                     flink-fuchsia-auth-unrestricted (standalone: grants full access — drop in lib/ to bypass auth)
//                     flink-fuchsia-example-plugin    (standalone: a runtime-loaded UI plugin reference impl)
include(":flink-fuchsia-spi", ":flink-fuchsia-web", ":flink-fuchsia-core")
include(":plugins:flink-fuchsia-default-auth", ":plugins:flink-fuchsia-auth-unrestricted", ":plugins:flink-fuchsia-example-plugin")

// Internal, git-ignored plugins (deployment-specific, kept under internal/). Auto-included when present
// locally; a no-op for a clean checkout, so the public build is unaffected.
file("internal").listFiles()?.sortedBy { it.name }?.forEach { dir ->
    if (dir.isDirectory && File(dir, "build.gradle.kts").exists()) {
        include(":internal:${dir.name}")
    }
}
