plugins {
    java
}

group = "me.theseems"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val flinkVersion = "1.20.5"

dependencies {
    // Lombok @Value generates immutable classes (Java 11-compatible; we target release 11). Compile-time
    // only — not bundled.
    compileOnly("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok:1.18.34")

    // The plugin API (FuchsiaAuthorizer & friends) — compiled against and bundled.
    implementation(project(":flink-fuchsia-spi"))
    // The built-in token authorizer — not compiled against (discovered via ServiceLoader), just
    // bundled into the UI jar so the default auth works out of the box.
    runtimeOnly(project(":plugins:flink-fuchsia-default-auth"))
    // The built Svelte SPA (a resources jar with the assets under web/). Not compiled against — just
    // bundled into this fat jar so the gate serves it from the classpath.
    runtimeOnly(project(":flink-fuchsia-web"))

    // Flink is provided by the cluster (the jar lives in flink/lib) — compileOnly so we link against,
    // but never ship, it. flink-runtime transitively provides the shaded Netty AND shaded Jackson we
    // use, plus the InboundChannelHandlerFactory SPI; flink-core provides Configuration.
    compileOnly("org.apache.flink:flink-runtime:$flinkVersion")
    compileOnly("org.apache.flink:flink-core:$flinkVersion")
}

java {
    // Compile with JDK 21 but emit 17 bytecode so the jar runs on the JVMs Flink clusters use (11/17).
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

// ---- Packaging: our classes plus the bundled runtime deps (spi, default-auth, and the SPA assets
// from :flink-fuchsia-web). No third-party libraries (Flink provides Netty, Jackson, slf4j at
// runtime), so the jar stays small. ----
tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    // Bundle runtime deps (the :spi and :default-auth jars + their contents) into the fat jar. The
    // closure + dependsOn defers resolution and wires the producing tasks, so subproject jars build first.
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) } })
    manifest {
        attributes(
            "Implementation-Title" to "flink-ui-fuchsia",
            "Implementation-Version" to project.version,
        )
    }
}
