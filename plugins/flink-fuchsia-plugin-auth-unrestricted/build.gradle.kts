// Standalone authorizer plugin granting unrestricted access. Own jar (not bundled); drop in lib/.
plugins {
    java
}

group = "me.theseems.fuchsia"
version = providers.gradleProperty("releaseVersion").getOrElse(libs.versions.fuchsia.get())

dependencies {
    // The API is provided at runtime by the fuchsia jar in lib/, so compileOnly.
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
