// Standalone reference plugin (own jar); contributes a runtime-loaded UI view, no SPA rebuild.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

val flinkVersion = "1.20.5"

dependencies {
    // All provided at runtime by the fuchsia jar in lib/, so compileOnly.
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
