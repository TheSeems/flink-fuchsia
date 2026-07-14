// Standalone reference plugin (own jar); contributes a runtime-loaded UI view, no SPA rebuild.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    // Provided at runtime by the fuchsia jar in lib/, so compileOnly.
    compileOnly(project(":flink-fuchsia-api"))
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
