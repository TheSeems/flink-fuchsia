plugins {
    java
}

group = "me.theseems"
// Release CI passes -PreleaseVersion=<tag> so the jar is named after the tag; local builds stay SNAPSHOT.
version = providers.gradleProperty("releaseVersion").getOrElse("1.0-SNAPSHOT")

repositories {
    mavenCentral()
}

dependencies {
    // Lombok @Value generates the immutable DTOs; compile-time only.
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    implementation(project(":flink-fuchsia-api"))

    runtimeOnly(project(":flink-fuchsia-web"))
    runtimeOnly(project(":plugins:flink-fuchsia-plugin-default-auth"))

    // Flink is provided by the cluster, so compileOnly — never ship it. flink-runtime transitively
    // brings the shaded Netty + Jackson and the InboundChannelHandlerFactory SPI we use.
    compileOnly(libs.flink.runtime)
    compileOnly(libs.flink.core)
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
