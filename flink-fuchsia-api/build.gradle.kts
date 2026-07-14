// The Fuchsia plugin API that authorizer and server plugins compile against. Flink is compileOnly
// (provided by the cluster) and only surfaces in the server-plugin types (PluginContext,
// ClusterInfo) — authorizer-only plugins never touch it.
plugins {
    java
}

group = "me.theseems.fuchsia"
version = providers.gradleProperty("releaseVersion").getOrElse(libs.versions.fuchsia.get())

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    compileOnly(libs.flink.core)
    // Shaded Jackson annotations on wire DTOs (ClusterInfo).
    compileOnly(libs.flink.runtime)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
