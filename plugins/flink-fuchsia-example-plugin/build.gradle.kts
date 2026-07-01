// A standalone reference plugin, built into its OWN jar (not bundled into the UI jar). Drop it into
// Flink's lib/ next to the fuchsia jar and it contributes a runtime-loaded UI view — no SPA rebuild.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

val flinkVersion = "1.20.5"

dependencies {
    // The Fuchsia server-plugin API (FuchsiaServerPlugin, Endpoint, HttpResult, …) is provided at
    // runtime by the fuchsia jar in lib/, so compileOnly here.
    compileOnly(project(":flink-fuchsia-core"))
    compileOnly(project(":flink-fuchsia-spi")) // FuchsiaAuthorizer, referenced by PluginContext
    compileOnly("org.apache.flink:flink-core:$flinkVersion") // Configuration, referenced by PluginContext
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
