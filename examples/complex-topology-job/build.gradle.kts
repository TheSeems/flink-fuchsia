// Demo/stress Flink job for the dashboard: ~33-vertex topology with a deliberate CPU hotspot
// (busy/backpressure coloring). Not a plugin — submit the jar to a running cluster:
//   bin/flink run -d examples/complex-topology-job/build/libs/complex-topology-job.jar
plugins {
    java
}

group = "me.theseems.fuchsia"

repositories {
    mavenCentral()
}

dependencies {
    // Provided by the cluster at runtime; the job jar ships only its own classes.
    compileOnly(libs.flink.streaming)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

tasks.jar {
    manifest {
        attributes("Main-Class" to "me.theseems.fuchsia.examples.ComplexTopology")
    }
}
