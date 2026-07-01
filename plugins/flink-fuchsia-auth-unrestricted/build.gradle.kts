// Standalone authorizer plugin granting unrestricted access. Own jar (not bundled); drop in lib/.
plugins {
    java
}

group = "me.theseems.fuchsia"

dependencies {
    // SPI provided at runtime by the fuchsia jar in lib/, so compileOnly.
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
