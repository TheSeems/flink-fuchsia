// Standalone authorizer plugin granting unrestricted access
plugins {
    java
}

group = "me.theseems.fuchsia"
version = providers.gradleProperty("releaseVersion").getOrElse(libs.versions.fuchsia.get())

dependencies {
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
