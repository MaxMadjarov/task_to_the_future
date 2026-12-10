# Task to the Future - Java 8
# Build and run with the same Java major version: Maven on JDK 8, Open Liberty on Java 8.
# Pinned, tested versions: Maven 3.9.16 (Temurin 8), Open Liberty 26.0.0.11 (OpenJ9 8). Same Liberty release in all modules.

# Runtime image; can be overridden with --build-arg LIBERTY_IMAGE=...
# (an ARG used in FROM must be declared before the first FROM)
ARG LIBERTY_IMAGE=open-liberty:26.0.0.11-kernel-slim-java8-openj9

# ---- Build stage: compile, run unit tests, package tasks.war ----
FROM maven:3.9.16-eclipse-temurin-8 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B package

# ---- Runtime stage: Open Liberty on Java 8 (OpenJ9) ----
# kernel-slim contains only the Liberty kernel; features.sh installs the features listed in server.xml.
FROM ${LIBERTY_IMAGE}
COPY --chown=1001:0 src/main/liberty/config/server.xml /config/
RUN features.sh
COPY --chown=1001:0 --from=build /build/target/tasks.war /config/apps/
RUN configure.sh

EXPOSE 9080
