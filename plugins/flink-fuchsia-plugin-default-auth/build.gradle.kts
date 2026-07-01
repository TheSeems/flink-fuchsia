// The built-in token authorizer: a fallback FuchsiaAuthorizer, bundled into the UI jar by default.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":flink-fuchsia-api"))
    // slf4j provided by Flink at runtime, so compileOnly.
    compileOnly(libs.slf4j.api)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
