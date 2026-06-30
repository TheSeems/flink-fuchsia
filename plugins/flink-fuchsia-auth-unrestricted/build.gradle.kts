// A standalone authorizer plugin that grants unrestricted access to everything. Built into its own
// jar (NOT bundled into the UI jar). Drop it in Flink's lib/ next to the fuchsia jar and — being a
// non-fallback authorizer — it takes precedence over the bundled token default.
plugins {
    java
}

group = "me.theseems.fuchsia"

dependencies {
    // The SPI is provided at runtime by the fuchsia jar in lib/, so compileOnly.
    compileOnly(project(":flink-fuchsia-spi"))
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
