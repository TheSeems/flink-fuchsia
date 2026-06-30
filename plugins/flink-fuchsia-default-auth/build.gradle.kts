// The built-in default authorizer (token based), à la Spring Security's generated password. An
// ordinary FuchsiaAuthorizer plugin — discovered via ServiceLoader, marked as a fallback so any real
// authorizer takes precedence. Bundled into the UI jar by default, but idiomatically its own artifact.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":flink-fuchsia-spi"))
    // slf4j for the startup banner; Flink provides it at runtime (in lib/), so compileOnly.
    compileOnly("org.slf4j:slf4j-api:1.7.36")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
