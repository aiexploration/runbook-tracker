#!/usr/bin/env bash
# shellcheck shell=bash
#
# Component lifecycle commands: build, start, stop, restart, status, logs, clean.
# Sourced by scripts/rbt.sh after lib/common.sh.

# ----------------------------------------------------------------------------
# Help texts
# ----------------------------------------------------------------------------
help_build() {
  cat <<EOF
Usage: rbt.sh build [component] [--no-cache] [--pull]

Build the images for the current version (${RBT_VERSION:-see VERSION}).
  backend, frontend   docker build -> runbook-tracker/<component>:<version>
  db                  pulls postgres:16-alpine
  all (default)       all of the above

Options:
  --no-cache   build without the Docker layer cache
  --pull       always pull newer base images
EOF
}

help_start() {
  cat <<'EOF'
Usage: rbt.sh start [component]

Start components in dependency order (db -> backend -> frontend), waiting for
each one's health check before starting the next, then print the URLs.
Starting a component also starts what it depends on. Fails with exit code 4 if
a component does not become healthy within RBT_HEALTH_TIMEOUT seconds (180).
Images must exist: run 'rbt.sh build' first.
EOF
}

help_stop() {
  cat <<'EOF'
Usage: rbt.sh stop [component]

Stop components gracefully in reverse dependency order (frontend -> backend -> db).
Containers and data are kept; 'start' brings them back. Use 'clean' to remove.
EOF
}

help_restart() {
  cat <<'EOF'
Usage: rbt.sh restart [component]

Stop then start the component(s), waiting for health. Same exit codes as start.
EOF
}

help_status() {
  cat <<'EOF'
Usage: rbt.sh status [component]

Print a table of component, state, health, image and published ports, plus the
deployed version. Exit code 0 when every listed component is running and
healthy, 1 otherwise (handy for scripts and monitoring).
EOF
}

help_logs() {
  cat <<'EOF'
Usage: rbt.sh logs [component] [-f|--follow] [--tail N] [--since DURATION]

Show container logs with timestamps (default: last 200 lines of every component).
  -f, --follow      stream new log lines until Ctrl-C
  --tail N          number of lines per component (default 200, "all" for everything)
  --since DURATION  e.g. 10m, 2h, 2026-12-04T09:00:00
EOF
}

help_clean() {
  cat <<'EOF'
Usage: rbt.sh clean [component] [--volumes] [--images] [--yes]

Remove containers (and, for 'all', the network). Data volumes are KEPT unless
--volumes is given.
  --volumes   also delete named volumes: db -> database, backend -> evidence files,
              all -> both. Irreversible: take a backup first. Asks for confirmation.
  --images    also delete runbook-tracker/<component> images (all tags).
  --yes, -y   do not ask for confirmation.
EOF
}

# ----------------------------------------------------------------------------
# build
# ----------------------------------------------------------------------------
check_source() { # <component>
  case "$1" in
    backend)
      [ -f "$RBT_ROOT/backend/pom.xml" ] \
        || die "$EXIT_PREREQ" "backend/pom.xml not found: backend source is not on this branch yet."
      ;;
    frontend)
      [ -f "$RBT_ROOT/frontend/package.json" ] \
        || die "$EXIT_PREREQ" "frontend/package.json not found: frontend source is not on this branch yet."
      [ -f "$RBT_ROOT/frontend/package-lock.json" ] \
        || die "$EXIT_PREREQ" "frontend/package-lock.json not found: the Docker build uses 'npm ci', which needs a lockfile."
      ;;
  esac
}

# build_component <component> <version> [extra build flags...]
build_component() {
  local comp=$1 v=$2
  shift 2
  case "$comp" in
    db)
      log_info "Pulling postgres image for db..."
      dc pull db
      ;;
    backend | frontend)
      check_source "$comp"
      log_info "Building $(image_name "$comp" "$v")..."
      dc_version "$v" build "$@" "$comp"
      log_ok "Built $(image_name "$comp" "$v")"
      ;;
  esac
}

cmd_build() {
  local component="all" no_cache=0 pull=0 comp
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_build; return 0 ;;
      --no-cache) no_cache=1 ;;
      --pull) pull=1 ;;
      -*) die "$EXIT_USAGE" "build: unknown option '$1' (see rbt.sh build --help)" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "build: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  for comp in $(resolve_components "$component"); do
    set --
    [ "$no_cache" = 1 ] && set -- "$@" --no-cache
    [ "$pull" = 1 ] && set -- "$@" --pull
    build_component "$comp" "$RBT_VERSION" "$@"
  done
}

# ----------------------------------------------------------------------------
# start / stop / restart
# ----------------------------------------------------------------------------
ensure_image() { # <component>
  local img
  case "$1" in
    backend | frontend)
      img=$(image_name "$1" "$RBT_VERSION")
      image_exists "$img" \
        || die "$EXIT_PREREQ" "Image $img not found. Build it first: ./scripts/rbt.sh build $1"
      ;;
  esac
}

# start_component <component>: up (no build) and wait for health.
start_component() {
  local comp=$1 rc=0 img="postgres:16-alpine"
  ensure_image "$comp"
  if [ "$comp" != "db" ]; then
    img=$(image_name "$comp" "$RBT_VERSION")
  fi
  log_info "Starting $comp ($img)..."
  dc up -d --no-build "$comp" || return "$EXIT_FAILURE"
  wait_for_healthy "$comp" || rc=$?
  return "$rc"
}

stop_component() {
  local comp=$1
  if [ "$(container_state "$comp")" = "absent" ]; then
    log_info "$comp is not created - nothing to stop."
    return 0
  fi
  log_info "Stopping $comp..."
  dc stop "$comp"
  log_ok "$comp stopped"
}

cmd_start() {
  local component="all" comp comps rc=0
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_start; return 0 ;;
      -*) die "$EXIT_USAGE" "start: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "start: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  [ "$RBT_VERSION_PINNED" = 1 ] && log_info "Using pinned RBT_VERSION=$RBT_VERSION"
  # Dependencies first, so each step reports its own health.
  case "$component" in
    backend) comps="db backend" ;;
    frontend) comps="db backend frontend" ;;
    *) comps=$(resolve_components "$component") ;;
  esac
  # Fail before touching anything if an image is missing.
  for comp in $comps; do
    ensure_image "$comp"
  done
  for comp in $comps; do
    start_component "$comp" || {
      rc=$?
      log_error "Start aborted: $comp did not become healthy. See diagnostics above; 'rbt.sh logs $comp' for more."
      return "$rc"
    }
  done
  print_urls
}

cmd_stop() {
  local component="all" comp comps
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_stop; return 0 ;;
      -*) die "$EXIT_USAGE" "stop: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "stop: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  if [ "$component" = "db" ] && is_running backend; then
    log_warn "backend is still running and will lose its database connection."
  fi
  comps=$(resolve_components "$component")
  # shellcheck disable=SC2086  # comps is a list of component names
  comps=$(reverse_words $comps)
  for comp in $comps; do
    stop_component "$comp"
  done
}

cmd_restart() {
  local component="all"
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_restart; return 0 ;;
      -*) die "$EXIT_USAGE" "restart: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "restart: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  cmd_stop "$component"
  cmd_start "$component"
}

# ----------------------------------------------------------------------------
# status
# ----------------------------------------------------------------------------
container_ports() { # <service> -> "127.0.0.1:3000->80, ..."
  local id
  id=$(container_id "$1")
  [ -n "$id" ] || { echo "-"; return 0; }
  docker port "$id" 2>/dev/null \
    | awk '{ split($1, a, "/"); printf "%s%s->%s", sep, $3, a[1]; sep = ", " } END { if (NR == 0) printf "-" }'
}

cmd_status() {
  local component="all" comp state health image ports id all_ok=0 fmt colour
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_status; return 0 ;;
      -*) die "$EXIT_USAGE" "status: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "status: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  fmt='%-10s %-11s %-10s %-36s %s\n'
  # shellcheck disable=SC2059  # fmt is a fixed local format string
  printf "$C_BOLD$fmt$C_RESET" COMPONENT STATE HEALTH IMAGE PORTS
  for comp in $(resolve_components "$component"); do
    state=$(container_state "$comp")
    health=$(container_health "$comp")
    id=$(container_id "$comp")
    if [ -n "$id" ]; then
      image=$(docker inspect -f '{{.Config.Image}}' "$id" 2>/dev/null || echo "?")
    else
      image="-"
    fi
    ports=$(container_ports "$comp")
    colour=$C_RED
    if [ "$state" = "running" ] && { [ "$health" = "healthy" ] || [ "$health" = "none" ]; }; then
      colour=$C_GREEN
    else
      all_ok=1
      [ "$health" = "starting" ] && colour=$C_YELLOW
    fi
    # shellcheck disable=SC2059  # fmt is a fixed local format string
    printf "%s$fmt%s" "$colour" "$comp" "$state" "$health" "$image" "$ports" "$C_RESET"
  done
  printf '\nDeployed version: %s%s\n' "$RBT_VERSION" "$([ "$RBT_VERSION_PINNED" = 1 ] && echo ' (pinned by RBT_VERSION)')"
  return "$all_ok"
}

# ----------------------------------------------------------------------------
# logs
# ----------------------------------------------------------------------------
cmd_logs() {
  local component="all" follow=0 tail="200" since="" comp
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_logs; return 0 ;;
      -f | --follow) follow=1 ;;
      --tail) [ $# -ge 2 ] || die "$EXIT_USAGE" "logs: --tail needs a value"; tail=$2; shift ;;
      --tail=*) tail=${1#*=} ;;
      --since) [ $# -ge 2 ] || die "$EXIT_USAGE" "logs: --since needs a value"; since=$2; shift ;;
      --since=*) since=${1#*=} ;;
      -*) die "$EXIT_USAGE" "logs: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "logs: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  set -- logs --timestamps --tail "$tail"
  [ "$follow" = 1 ] && set -- "$@" --follow
  [ -n "$since" ] && set -- "$@" --since "$since"
  for comp in $(resolve_components "$component"); do
    set -- "$@" "$comp"
  done
  dc "$@"
}

# ----------------------------------------------------------------------------
# clean
# ----------------------------------------------------------------------------
component_volume() { # <component> -> named volume or empty
  case "$1" in
    db) echo "${COMPOSE_PROJECT_NAME}_db-data" ;;
    backend) echo "${COMPOSE_PROJECT_NAME}_evidence" ;;
    *) echo "" ;;
  esac
}

remove_images() { # <component>
  local repo="$RBT_IMAGE_PREFIX/$1" ids
  ids=$(docker images -q "$repo" | sort -u)
  if [ -z "$ids" ]; then
    log_info "No $repo images to remove."
    return 0
  fi
  log_info "Removing $repo images..."
  # shellcheck disable=SC2086  # ids is a whitespace-separated list of image IDs
  docker image rm -f $ids >/dev/null
  log_ok "Removed $repo images"
}

cmd_clean() {
  local component="all" volumes=0 images=0 comp vol
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_clean; return 0 ;;
      --volumes) volumes=1 ;;
      --images) images=1 ;;
      -y | --yes) export RBT_ASSUME_YES=1 ;;
      -*) die "$EXIT_USAGE" "clean: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "clean: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  require_docker
  if [ "$volumes" = 1 ]; then
    log_warn "--volumes permanently deletes data for: $component (database and/or evidence files)."
    confirm "Delete volumes for '$component'? A backup is strongly recommended first." \
      || die "$EXIT_FAILURE" "Aborted by user."
  fi

  if [ "$component" = "all" ]; then
    log_info "Removing containers and network..."
    if [ "$volumes" = 1 ]; then
      dc down --remove-orphans --volumes
    else
      dc down --remove-orphans
    fi
  else
    log_info "Removing $component container..."
    dc rm --stop --force "$component"
    if [ "$volumes" = 1 ]; then
      vol=$(component_volume "$component")
      if [ -n "$vol" ] && docker volume inspect "$vol" >/dev/null 2>&1; then
        docker volume rm "$vol" >/dev/null
        log_ok "Removed volume $vol"
      fi
    fi
  fi

  if [ "$images" = 1 ]; then
    for comp in $(resolve_components "$component"); do
      [ "$comp" = "db" ] && continue
      remove_images "$comp"
    done
  fi
  log_ok "Clean complete."
}
