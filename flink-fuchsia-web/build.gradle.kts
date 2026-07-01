// The Svelte SPA, built by Vite and packaged as a resources jar (assets under `web/`). Kept as its own
// module so the Node/Vite toolchain stays out of the Java modules — `flink-fuchsia-core` just depends on
// this and bundles it into the deployable fat jar, so the gate serves the SPA from the classpath. There
// are no Java sources here; the `java` plugin is only used to produce a standard resources jar.
plugins {
    java
}

group = "me.theseems"
version = "1.0-SNAPSHOT"

// No Java to compile, but tag the jar's variant as JVM 11-compatible so flink-fuchsia-core (which
// targets release 11) can put this resources jar on its runtime classpath.
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// ---- Frontend (Svelte SPA) build wiring ------------------------------------
val isWindows = System.getProperty("os.name").lowercase().contains("win")
val npm = if (isWindows) "npm.cmd" else "npm"
val frontendDir = layout.projectDirectory.dir("frontend")

val npmInstall by tasks.registering(Exec::class) {
    workingDir = frontendDir.asFile
    inputs.file(frontendDir.file("package.json"))
    inputs.file(frontendDir.file("package-lock.json")).optional()
    outputs.dir(frontendDir.dir("node_modules"))
    commandLine(npm, "install")
}

val buildFrontend by tasks.registering(Exec::class) {
    dependsOn(npmInstall)
    workingDir = frontendDir.asFile
    inputs.dir(frontendDir.dir("src"))
    inputs.file(frontendDir.file("vite.config.ts"))
    inputs.file(frontendDir.file("package.json"))
    // Vite emits straight into this module's resources so the assets land in the jar under web/.
    outputs.dir(layout.projectDirectory.dir("src/main/resources/web"))
    commandLine(npm, "run", "build")
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(buildFrontend)
}
