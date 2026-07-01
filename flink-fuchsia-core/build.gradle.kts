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
    // Lombok @Value generates the immutable DTOs; compile-time only.
    compileOnly("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok:1.18.34")

    implementation(project(":flink-fuchsia-spi"))
    // Default authorizer — discovered via ServiceLoader, bundled so default auth works out of the box.
    runtimeOnly(project(":plugins:flink-fuchsia-default-auth"))
    // The built Svelte SPA (resources jar under web/), bundled so the gate serves it from the classpath.
    runtimeOnly(project(":flink-fuchsia-web"))

    // Flink is provided by the cluster, so compileOnly — never ship it. flink-runtime transitively
    // brings the shaded Netty + Jackson and the InboundChannelHandlerFactory SPI we use.
    compileOnly("org.apache.flink:flink-runtime:$flinkVersion")
    compileOnly("org.apache.flink:flink-core:$flinkVersion")
}

java {
    // JDK 21 toolchain, release-11 bytecode so the jar runs on the JVMs Flink clusters use.
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

// Fat jar: our classes + bundled runtime deps (spi, default-auth, SPA). No third-party libs, so it
// stays small (Flink provides Netty/Jackson/slf4j at runtime).
tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    // Closure + dependsOn defer resolution and wire the producing tasks, so subproject jars build first.
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) } })
    manifest {
        attributes(
            "Implementation-Title" to "flink-ui-fuchsia",
            "Implementation-Version" to project.version,
        )
    }
}
