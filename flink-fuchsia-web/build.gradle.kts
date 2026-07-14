// The Svelte SPA, built by Vite into a resources jar (assets under `web/`). Its own module keeps the
// Node/Vite toolchain out of the Java modules. The `java` plugin only produces the resources jar.
plugins {
    java
}

group = "me.theseems"
version = providers.gradleProperty("releaseVersion").getOrElse(libs.versions.fuchsia.get())

// Tag the jar's variant as JVM 11-compatible so flink-fuchsia-core (release 11) accepts it on its
// runtime classpath.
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
    // Vite emits into this module's resources so the assets land in the jar under web/.
    outputs.dir(layout.projectDirectory.dir("src/main/resources/web"))
    commandLine(npm, "run", "build")
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(buildFrontend)
}
