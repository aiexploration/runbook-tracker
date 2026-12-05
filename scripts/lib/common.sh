#!/usr/bin/env bash
# shellcheck shell=bash
#
# Shared functions for scripts/rbt.sh: logging, prerequisites, environment
# loading, docker compose wrappers and health checks.
#
# Sourced, never executed. Compatible with bash 3.2 (macOS) and bash 4/5 (Linux):
# no associative arrays, no mapfile, no ${var,,}, no empty-array expansion.

# ----------------------------------------------------------------------------
# Paths and constants
# ----------------------------------------------------------------------------
RBT_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
RBT_DEPLOY_DIR="$RBT_ROOT/deploy"
RBT_COMPOSE_FILE="$RBT_DEPLOY_DIR/docker-compose.yml"
RBT_ENV_FILE="$RBT_DEPLOY_DIR/.env"
RBT_ENV_EXAMPLE="$RBT_DEPLOY_DIR/env/.env.example"
RBT_HISTORY_FILE="$RBT_DEPLOY_DIR/.release-history"
RBT_LOCK_DIR="$RBT_DEPLOY_DIR/.rbt.lock"
RBT_IMAGE_PREFIX="runbook-tracker"
RBT_ALL_COMPONENTS="db backend frontend"

# Exit codes (documented in rbt.sh --help and the operations guide).
EXIT_OK=0
EXIT_FAILURE=1
EXIT_USAGE=2
EXIT_PREREQ=3
EXIT_UNHEALTHY=4
EXIT_ROLLED_BACK=5
EXIT_ROLLBACK_FAILED=6
export EXIT_OK EXIT_FAILURE EXIT_USAGE EXIT_PREREQ EXIT_UNHEALTHY EXIT_ROLLED_BACK EXIT_ROLLBACK_FAILED

# ----------------------------------------------------------------------------
# Logging: timestamp + level on stderr; colour only on a TTY and without NO_COLOR.
# ----------------------------------------------------------------------------
C_RESET=""; C_RED=""; C_YELLOW=""; C_GREEN=""; C_BLUE=""; C_BOLD=""
setup_colour() {
  if [ -t 2 ] && [ -z "${NO_COLOR:-}" ] && [ "${RBT_NO_COLOR:-0}" != "1" ]; then
    C_RESET=$'\033[0m'; C_RED=$'\033[31m'; C_YELLOW=$'\033[33m'
    C_GREEN=$'\033[32m'; C_BLUE=$'\033[34m'; C_BOLD=$'\033[1m'
  else
    C_RESET=""; C_RED=""; C_YELLOW=""; C_GREEN=""; C_BLUE=""; C_BOLD=""
  fi
}

_log() {
  local level=$1 colour=$2 ts
  shift 2
  ts=$(date '+%Y-%m-%d %H:%M:%S')
  printf '%s %s%-5s%s %s\n' "$ts" "$colour" "$level" "$C_RESET" "$*" >&2
}
log_info()  { _log INFO  "$C_BLUE" "$@"; }
log_ok()    { _log OK    "$C_GREEN" "$@"; }
log_warn()  { _log WARN  "$C_YELLOW" "$@"; }
log_error() { _log ERROR "$C_RED" "$@"; }
log_debug() { if [ "${RBT_DEBUG:-0}" = "1" ]; then _log DEBUG "" "$@"; fi; }

# die <exit-code> <message...>
die() {
  local code=$1
  shift
  log_error "$@"
  exit "$code"
}

# ----------------------------------------------------------------------------
# Prerequisites
# ----------------------------------------------------------------------------
require_cmd() {
  local cmd
  for cmd in "$@"; do
    command -v "$cmd" >/dev/null 2>&1 \
      || die "$EXIT_PREREQ" "Required command '$cmd' not found on PATH. See docs/operations/operations-guide.md#prerequisites."
  done
}

# Docker CLI + daemon + compose v2 plugin.
require_docker() {
  require_cmd docker
  docker info >/dev/null 2>&1 \
    || die "$EXIT_PREREQ" "Docker daemon is not reachable. Start Docker Desktop (or the docker service) and retry."
  docker compose version >/dev/null 2>&1 \
    || die "$EXIT_PREREQ" "'docker compose' (Compose v2 plugin) is not available. Install Docker Desktop or the compose plugin."
}

# ----------------------------------------------------------------------------
# Environment
# ----------------------------------------------------------------------------
# Creates deploy/.env from the example on first run, then exports each KEY=value
# that is not already set in the shell (shell wins, as with docker compose).
load_env() {
  if [ ! -f "$RBT_ENV_FILE" ]; then
    [ -f "$RBT_ENV_EXAMPLE" ] || die "$EXIT_PREREQ" "Missing $RBT_ENV_EXAMPLE"
    cp "$RBT_ENV_EXAMPLE" "$RBT_ENV_FILE"
    chmod 600 "$RBT_ENV_FILE" 2>/dev/null || true
    log_warn "Created deploy/.env from deploy/env/.env.example (laptop defaults). Review it before sharing this host."
  fi

  local line key val
  while IFS= read -r line || [ -n "$line" ]; do
    line=${line%$'\r'}
    # trim leading whitespace
    line=${line#"${line%%[![:space:]]*}"}
    case "$line" in
      '' | '#'*) continue ;;
    esac
    key=${line%%=*}
    case "$key" in
      *[!A-Za-z0-9_]* | [0-9]* | '') log_warn "Ignoring malformed line in deploy/.env: $line"; continue ;;
    esac
    [ "$key" = "$line" ] && { log_warn "Ignoring line without '=' in deploy/.env: $line"; continue; }
    val=${line#*=}
    # strip one pair of surrounding quotes
    case "$val" in
      \"*\") val=${val#\"}; val=${val%\"} ;;
      \'*\') val=${val#\'}; val=${val%\'} ;;
    esac
    if [ -z "${!key+x}" ]; then
      export "$key=$val"
    fi
  done <"$RBT_ENV_FILE"

  : "${COMPOSE_PROJECT_NAME:=runbook-tracker}"
  : "${RBT_HEALTH_TIMEOUT:=180}"
  : "${RBT_BACKUP_DIR:=backups}"
  : "${RBT_DB_NAME:=runbook}"
  : "${RBT_DB_USER:=runbook}"
  : "${RBT_BIND_ADDRESS:=127.0.0.1}"
  : "${RBT_FRONTEND_HOST_PORT:=3000}"
  : "${RBT_BACKEND_HOST_PORT:=8080}"
  : "${RBT_DB_HOST_PORT:=5432}"
  export COMPOSE_PROJECT_NAME RBT_HEALTH_TIMEOUT RBT_BACKUP_DIR RBT_DB_NAME RBT_DB_USER

  # Version: pinned (shell or deploy/.env) > last successful release > VERSION file.
  if [ -n "${RBT_VERSION:-}" ]; then
    RBT_VERSION_PINNED=1
  else
    RBT_VERSION_PINNED=0
    RBT_VERSION=$(current_version)
  fi
  export RBT_VERSION RBT_VERSION_PINNED
}

# ----------------------------------------------------------------------------
# Release history: deploy/.release-history, one pipe-separated line per change:
#   timestamp|action|version|previous|result|user
# result is ok, failed-rolled-back or failed.
# ----------------------------------------------------------------------------
file_version() {
  if [ -f "$RBT_ROOT/VERSION" ]; then
    tr -d ' \t\r\n' <"$RBT_ROOT/VERSION"
  else
    echo "0.0.0"
  fi
}

# Version of the last successful deploy/rollback, else the VERSION file.
current_version() {
  local v=""
  if [ -f "$RBT_HISTORY_FILE" ]; then
    v=$(awk -F'|' '!/^#/ && $5 == "ok" { v = $3 } END { print v }' "$RBT_HISTORY_FILE")
  fi
  [ -n "$v" ] || v=$(file_version)
  echo "$v"
}

# Version that was live before the current one (empty if unknown).
previous_version() {
  [ -f "$RBT_HISTORY_FILE" ] || return 0
  awk -F'|' '!/^#/ && $5 == "ok" { p = $4 } END { print p }' "$RBT_HISTORY_FILE"
}

record_release() { # <action> <version> <previous> <result>
  if [ ! -f "$RBT_HISTORY_FILE" ]; then
    echo "# timestamp|action|version|previous|result|user" >"$RBT_HISTORY_FILE"
  fi
  printf '%s|%s|%s|%s|%s|%s\n' "$(date -u '+%Y-%m-%dT%H:%M:%SZ')" "$1" "$2" "$3" "$4" "${USER:-$(id -un 2>/dev/null || echo unknown)}" >>"$RBT_HISTORY_FILE"
}

valid_version() {
  local re='^[0-9]+\.[0-9]+\.[0-9]+([-.][0-9A-Za-z.-]+)?$'
  [[ $1 =~ $re ]]
}

# ----------------------------------------------------------------------------
# Locking for state-changing commands (deploy, rollback, restore).
# ----------------------------------------------------------------------------
acquire_lock() {
  if ! mkdir "$RBT_LOCK_DIR" 2>/dev/null; then
    die "$EXIT_FAILURE" "Another rbt.sh operation holds the lock ($RBT_LOCK_DIR, owner: $(cat "$RBT_LOCK_DIR/owner" 2>/dev/null || echo unknown)). Remove the directory if no other run is active."
  fi
  echo "pid $$ $(date -u '+%Y-%m-%dT%H:%M:%SZ') ${USER:-$(id -un 2>/dev/null || echo unknown)}" >"$RBT_LOCK_DIR/owner"
  trap release_lock EXIT
}
release_lock() {
  rm -rf "$RBT_LOCK_DIR" 2>/dev/null || true
}

# ----------------------------------------------------------------------------
# Docker compose helpers
# ----------------------------------------------------------------------------
dc() {
  docker compose -f "$RBT_COMPOSE_FILE" --env-file "$RBT_ENV_FILE" "$@"
}

# dc_version <version> <compose args...>: run compose against a specific image tag.
dc_version() {
  local v=$1
  shift
  RBT_VERSION="$v" docker compose -f "$RBT_COMPOSE_FILE" --env-file "$RBT_ENV_FILE" "$@"
}

image_name() { # <component> <version>
  echo "$RBT_IMAGE_PREFIX/$1:$2"
}

image_exists() {
  docker image inspect "$1" >/dev/null 2>&1
}

container_id() { # <service>  (includes stopped containers)
  dc ps -a -q "$1" 2>/dev/null | head -n 1
}

container_state() { # <service> -> running|exited|restarting|...|absent
  local id
  id=$(container_id "$1")
  if [ -z "$id" ]; then
    echo "absent"
    return 0
  fi
  docker inspect -f '{{.State.Status}}' "$id" 2>/dev/null || echo "unknown"
}

container_health() { # <service> -> healthy|unhealthy|starting|none|-
  local id
  id=$(container_id "$1")
  if [ -z "$id" ]; then
    echo "-"
    return 0
  fi
  docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' "$id" 2>/dev/null || echo "unknown"
}

is_running() {
  [ "$(container_state "$1")" = "running" ]
}

show_diagnostics() { # <service>
  local id
  id=$(container_id "$1")
  [ -n "$id" ] || return 0
  log_info "Recent health-check output for $1:"
  docker inspect -f '{{if .State.Health}}{{range .State.Health.Log}}  [exit {{.ExitCode}}] {{.Output}}{{end}}{{else}}  (no healthcheck){{end}}' "$id" 2>/dev/null \
    | tail -n 10 >&2 || true
  log_info "Last 40 log lines for $1:"
  dc logs --no-color --tail 40 "$1" >&2 2>&1 || true
}

# wait_for_healthy <service> [timeout-seconds]
# Polls docker inspect until the container is healthy. Fails fast if the
# container exits or is marked unhealthy; fails on timeout. Returns EXIT_UNHEALTHY.
wait_for_healthy() {
  local svc=$1 timeout=${2:-$RBT_HEALTH_TIMEOUT} start state health
  start=$SECONDS
  log_info "Waiting up to ${timeout}s for $svc to become healthy..."
  while :; do
    state=$(container_state "$svc")
    health=$(container_health "$svc")
    log_debug "$svc state=$state health=$health"
    case "$state/$health" in
      running/healthy | running/none)
        log_ok "$svc is healthy ($((SECONDS - start))s)"
        return 0
        ;;
      exited/* | dead/*)
        log_error "$svc container is '$state' - it stopped while starting."
        show_diagnostics "$svc"
        return "$EXIT_UNHEALTHY"
        ;;
      running/unhealthy)
        log_error "$svc is UNHEALTHY (health check failed its retries)."
        show_diagnostics "$svc"
        return "$EXIT_UNHEALTHY"
        ;;
    esac
    if [ $((SECONDS - start)) -ge "$timeout" ]; then
      log_error "Timed out after ${timeout}s waiting for $svc (state=$state, health=$health)."
      show_diagnostics "$svc"
      return "$EXIT_UNHEALTHY"
    fi
    sleep 3
  done
}

# ----------------------------------------------------------------------------
# Components
# ----------------------------------------------------------------------------
# resolve_components [component] -> space-separated list in dependency order.
resolve_components() {
  case "${1:-all}" in
    all) echo "$RBT_ALL_COMPONENTS" ;;
    db | backend | frontend) echo "$1" ;;
    *) die "$EXIT_USAGE" "Unknown component '$1'. Use one of: db, backend, frontend, all." ;;
  esac
}

reverse_words() {
  local w out=""
  for w in "$@"; do out="$w $out"; done
  echo "${out% }"
}

is_component() {
  case "$1" in db | backend | frontend | all) return 0 ;; *) return 1 ;; esac
}

print_urls() {
  local host=$RBT_BIND_ADDRESS
  [ "$host" = "0.0.0.0" ] && host="localhost"
  [ "$host" = "127.0.0.1" ] && host="localhost"
  printf '\n%sRunbook Tracker %s%s\n' "$C_BOLD" "$RBT_VERSION" "$C_RESET" >&2
  printf '  Web UI      http://%s:%s\n' "$host" "$RBT_FRONTEND_HOST_PORT" >&2
  printf '  REST API    http://%s:%s/api/v1\n' "$host" "$RBT_BACKEND_HOST_PORT" >&2
  printf '  Health      http://%s:%s/actuator/health\n' "$host" "$RBT_BACKEND_HOST_PORT" >&2
  printf '  PostgreSQL  %s:%s (db %s, user %s)\n\n' "$host" "$RBT_DB_HOST_PORT" "$RBT_DB_NAME" "$RBT_DB_USER" >&2
}

# confirm <question>: yes if RBT_ASSUME_YES=1; refuses without a TTY.
confirm() {
  local answer
  if [ "${RBT_ASSUME_YES:-0}" = "1" ]; then
    return 0
  fi
  if [ ! -t 0 ]; then
    die "$EXIT_USAGE" "Confirmation required but no terminal is attached. Re-run with --yes."
  fi
  printf '%s%s [y/N]%s ' "$C_YELLOW" "$1" "$C_RESET" >&2
  read -r answer || answer=""
  case "$answer" in
    y | Y | yes | YES | Yes) return 0 ;;
    *) return 1 ;;
  esac
}
