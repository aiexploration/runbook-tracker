# syntax=docker/dockerfile:1
#
# Runbook Tracker frontend image (React + TypeScript + Vite, served by nginx).
#
#   docker build -t runbook-tracker/frontend:0.1.0 --build-arg VERSION=0.1.0 frontend/
#
# Build provenance: release images only from commits whose CI (frontend-ci.yml and
# the docker.yml smoke test) passed. See docs/operations/operations-guide.md.
#
# Stage 1 installs dependencies in their own layer (re-used until the lockfile
# changes) and runs the Vite build. Stage 2 serves dist/ from nginx as the
# unprivileged "nginx" user.

############################
# Build stage
############################
FROM node:22-alpine AS build
WORKDIR /workspace

# Dependency layer: only invalidated when package.json / package-lock.json change.
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

# Application layer.
COPY . .
RUN npm run build

############################
# Runtime stage
############################
FROM nginx:1.27-alpine AS runtime

ARG VERSION=0.1.0
LABEL org.opencontainers.image.title="runbook-tracker-frontend" \
      org.opencontainers.image.description="Runbook Tracker web UI" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.source="https://github.com/aiexploration/runbook-tracker"

# Our nginx.conf is a complete main config: pid and temp paths live in /tmp so the
# server runs without root. Remove the stock site and give "nginx" the dirs it needs.
RUN rm -f /etc/nginx/conf.d/default.conf \
 && mkdir -p /var/cache/nginx \
 && chown -R nginx:nginx /var/cache/nginx /usr/share/nginx/html

COPY nginx.conf /etc/nginx/nginx.conf
COPY --from=build --chown=nginx:nginx /workspace/dist/ /usr/share/nginx/html/

ENV NGINX_ENTRYPOINT_QUIET_LOGS=1

# Port 80 inside the container. Docker (20.10+) sets
# net.ipv4.ip_unprivileged_port_start=0 in the container's network namespace, so a
# non-root process may bind it; docker-compose.yml also sets the sysctl explicitly.
USER nginx
EXPOSE 80

HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1

CMD ["nginx", "-g", "daemon off;"]
