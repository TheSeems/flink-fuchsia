// The Fuchsia plugin API: dependency-free contract (FuchsiaAuthorizer, Principal, …) that authorizer
// plugins compile against. No Flink, no Netty — just the SPI.
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    // Lombok @Value generates the immutable data classes (Java 11-compatible). Compile-time only.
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
