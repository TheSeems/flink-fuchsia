# The official flink image with the Fuchsia jar in lib/ — everything else is the base image's.
#   docker build -f docker/flink-fuchsia/Dockerfile -t flink-fuchsia:1.20 .   # context = repo root
#   docker run --rm -p 8081:8081 flink-fuchsia:1.20 jobmanager

ARG FLINK_VERSION=1.20.3
ARG FLINK_IMAGE=flink:1.20.3-scala_2.12-java17

# Separate stage so the Java stage needs no Node toolchain.
FROM node:20-bookworm-slim AS frontend
WORKDIR /src/flink-fuchsia-web/frontend
COPY flink-fuchsia-web/frontend/package.json flink-fuchsia-web/frontend/package-lock.json ./
RUN npm ci
COPY flink-fuchsia-web/frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS jars
WORKDIR /src
# Wrapper first: the Gradle distribution download caches as its own layer.
COPY gradlew gradle.properties settings.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --version --no-daemon
COPY flink-fuchsia-api flink-fuchsia-api
COPY flink-fuchsia-core flink-fuchsia-core
COPY flink-fuchsia-web/build.gradle.kts flink-fuchsia-web/
COPY --from=frontend /src/flink-fuchsia-web/src/main/resources/web flink-fuchsia-web/src/main/resources/web
RUN ./gradlew --no-daemon -x buildFrontend -x npmInstall :flink-fuchsia-core:jar

FROM ${FLINK_IMAGE}

ARG FLINK_VERSION
LABEL org.opencontainers.image.title="Flink Fuchsia" \
      org.opencontainers.image.description="Apache Flink ${FLINK_VERSION} with the Fuchsia authorization-aware dashboard" \
      org.opencontainers.image.source="https://github.com/TheSeems/flink-fuchsia" \
      org.opencontainers.image.licenses="MIT"

USER root
COPY --from=jars /src/flink-fuchsia-core/build/libs/flink-fuchsia-core-*.jar /opt/flink/lib/
RUN chown flink:flink /opt/flink/lib/flink-fuchsia-core-*.jar
USER flink
