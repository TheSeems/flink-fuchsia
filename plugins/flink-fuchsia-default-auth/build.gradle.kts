// The built-in token authorizer: a fallback FuchsiaAuthorizer, bundled into the UI jar by default.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":flink-fuchsia-spi"))
    // slf4j provided by Flink at runtime, so compileOnly.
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
