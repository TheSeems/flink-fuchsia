plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "fuchsia"

include(":flink-fuchsia-api", ":flink-fuchsia-web", ":flink-fuchsia-core")

includeAllFromFolder("plugins")
includeAllFromFolder("examples")

// Git-ignored internal plugins under internal/: auto-included when present, a no-op for clean checkouts.
includeAllFromFolder("internal")


fun includeAllFromFolder(path: String) {
    file(path).listFiles()?.sortedBy { it.name }?.forEach { dir ->
        if (dir.isDirectory && File(dir, "build.gradle.kts").exists()) {
            include(":$path:${dir.name}")
        }
    }
}
