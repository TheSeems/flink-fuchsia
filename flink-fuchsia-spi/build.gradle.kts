// The dependency-free Fuchsia plugin API that authorizer plugins compile against.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    // Lombok @Value generates the immutable DTOs; compile-time only.
    compileOnly("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok:1.18.34")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}
