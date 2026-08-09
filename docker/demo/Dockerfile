# One-container demo: the flink-fuchsia image + JobManager, TaskManager and a demo job.
#   docker build -f docker/flink-fuchsia/Dockerfile -t flink-fuchsia .            # context = repo root
#   docker build -f docker/demo/Dockerfile --build-arg BASE_IMAGE=flink-fuchsia -t flink-fuchsia-demo .
#   docker run --rm -p 8081:8081 flink-fuchsia-demo

ARG BASE_IMAGE=ghcr.io/theseems/flink-fuchsia:latest-flink1.20

# The core jar (and the SPA with it) is already in the base image, so no Node toolchain here.
FROM eclipse-temurin:21-jdk AS jars
WORKDIR /src
COPY gradlew gradle.properties settings.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --version --no-daemon
COPY flink-fuchsia-api flink-fuchsia-api
# Build scripts only: settings.gradle.kts includes these projects, but nothing here builds them.
COPY flink-fuchsia-web/build.gradle.kts flink-fuchsia-web/
COPY flink-fuchsia-core/build.gradle.kts flink-fuchsia-core/
COPY plugins plugins
COPY examples examples
RUN ./gradlew --no-daemon \
      :plugins:flink-fuchsia-plugin-auth-unrestricted:jar \
      :examples:flink-fuchsia-plugin-example:jar \
      :examples:complex-topology-job:jar

FROM ${BASE_IMAGE}

LABEL org.opencontainers.image.title="Flink Fuchsia demo" \
      org.opencontainers.image.description="Single-container Flink session cluster with the Fuchsia dashboard and a demo job" \
      org.opencontainers.image.source="https://github.com/TheSeems/flink-fuchsia" \
      org.opencontainers.image.licenses="MIT"

USER root
# Staged, not installed: the entrypoint copies these into lib/ per the env toggles below.
COPY --from=jars /src/plugins/flink-fuchsia-plugin-auth-unrestricted/build/libs/*.jar /opt/fuchsia/optional/auth-unrestricted.jar
COPY --from=jars /src/examples/flink-fuchsia-plugin-example/build/libs/*.jar /opt/fuchsia/optional/plugin-example.jar
COPY --from=jars /src/examples/complex-topology-job/build/libs/complex-topology-job*.jar /opt/fuchsia/demo-job.jar
COPY docker/demo/entrypoint.sh /opt/fuchsia/entrypoint.sh
RUN chmod +x /opt/fuchsia/entrypoint.sh && chown -R flink:flink /opt/fuchsia /opt/flink/lib
USER flink

ENV FUCHSIA_AUTH=open \
    FUCHSIA_DEMO_JOB=true \
    FUCHSIA_EXAMPLE_PLUGIN=true \
    FUCHSIA_TASK_SLOTS=4

EXPOSE 8081
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=10 \
    CMD curl -fsS http://localhost:8081/config > /dev/null || exit 1

ENTRYPOINT ["/opt/fuchsia/entrypoint.sh"]
