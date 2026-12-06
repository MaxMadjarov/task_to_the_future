# Build and run the Task API on Java 8 + WildFly 26.1 (the last WildFly for Java EE 8 / javax.*)
#
#   docker build -t tasks:java-08 .
#   docker run --rm -p 8080:8080 tasks:java-08

# ---- Stage 1: build the WAR with Maven on JDK 8 ----
FROM maven:3.9-eclipse-temurin-8 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---- Stage 2: run it on WildFly with a Java 8 JRE ----
FROM eclipse-temurin:8-jre

ARG WILDFLY_VERSION=26.1.3.Final
ENV JBOSS_HOME=/opt/wildfly

ADD https://github.com/wildfly/wildfly/releases/download/${WILDFLY_VERSION}/wildfly-${WILDFLY_VERSION}.tar.gz /tmp/wildfly.tar.gz
RUN tar -xzf /tmp/wildfly.tar.gz -C /opt \
 && mv /opt/wildfly-${WILDFLY_VERSION} ${JBOSS_HOME} \
 && rm /tmp/wildfly.tar.gz \
 && useradd --system --home-dir ${JBOSS_HOME} wildfly \
 && chown -R wildfly:wildfly ${JBOSS_HOME}

COPY --from=build --chown=wildfly:wildfly /app/target/tasks.war ${JBOSS_HOME}/standalone/deployments/

USER wildfly
EXPOSE 8080
CMD ["/opt/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
