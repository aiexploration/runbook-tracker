# syntax=docker/dockerfile:1
#
# Runbook Tracker backend image (Spring Boot 3 / Java 21).
#
#   docker build -t runbook-tracker/backend:0.1.0 --build-arg VERSION=0.1.0 backend/
#
# Build provenance: release images only from commits whose CI (ci.yml and the
# docker.yml smoke test) passed. See docs/operations/operations-guide.md.
#
# Stage 1 resolves dependencies in their own layer (re-used until pom.xml changes),
# then packages the fat jar. Stage 2 is a slim JRE image running as a non-root user.

############################
# Build stage
############################
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Dependency layer: only invalidated when pom.xml changes.
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

# Application layer.
COPY src ./src
RUN mvn -B -ntp package -DskipTests \
 && cp target/*.jar /workspace/app.jar

############################
# Runtime stage
############################
FROM eclipse-temurin:21-jre AS runtime

ARG VERSION=0.1.0
LABEL org.opencontainers.image.title="runbook-tracker-backend" \
      org.opencontainers.image.description="Runbook Tracker REST API" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.source="https://github.com/aiexploration/runbook-tracker"

# curl is used by the HEALTHCHECK; install it only if the base image lacks it.
RUN if ! command -v curl >/dev/null 2>&1; then \
      apt-get update \
      && apt-get install -y --no-install-recommends curl \
      && rm -rf /var/lib/apt/lists/*; \
    fi

# Dedicated unprivileged user (fixed UID/GID so volume ownership is predictable).
RUN groupadd --system --gid 10001 rbt \
 && useradd --system --uid 10001 --gid rbt --home-dir /app --shell /usr/sbin/nologin rbt \
 && mkdir -p /app /data/evidence \
 && chown -R rbt:rbt /app /data/evidence

WORKDIR /app
COPY --from=build --chown=rbt:rbt /workspace/app.jar /app/app.jar

ENV RBT_PORT=8080 \
    RBT_EVIDENCE_ROOT=/data/evidence \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"

# Evidence files live on a volume so they survive container replacement.
# A named volume mounted here inherits the rbt ownership set above on first use.
VOLUME ["/data/evidence"]

USER rbt:rbt
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=5 \
  CMD curl -fsS "http://localhost:${RBT_PORT}/actuator/health/readiness" >/dev/null || exit 1

# exec so java is PID 1 and receives SIGTERM for Spring's graceful shutdown.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
