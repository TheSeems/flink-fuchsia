// The built-in default authorizer (token based), à la Spring Security's generated password. An
// ordinary FuchsiaAuthorizer plugin — discovered via ServiceLoader, marked as a fallback so any real
// authorizer takes precedence. Bundled into the UI jar by default, but idiomatically its own artifact.
plugins {
    java
}

group = "me.theseems.fuchsia"

dependencies {
    implementation(project(":fuchsia-spi"))
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
