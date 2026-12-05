#!/usr/bin/env bash
# shellcheck shell=bash
#
# test command: backend 'mvn -B verify', frontend 'npm ci && npm test'.
# Uses local mvn/npm when installed, otherwise runs inside the same base images
# the Dockerfiles use, on a copy of the source (so the host checkout is not
# polluted with root-owned or wrong-architecture files).

RBT_MAVEN_IMAGE="maven:3.9-eclipse-temurin-21"
RBT_NODE_IMAGE="node:22-alpine"

help_test() {
  cat <<EOF
Usage: rbt.sh test [component] [--container]

Run the automated tests.
  backend    mvn -B verify   (format check, compile, unit and slice tests)
  frontend   npm ci && npm test
  db         nothing to test (skipped)
  all        backend then frontend (default)

Local mvn / npm are used when found on PATH; otherwise the tests run in
$RBT_MAVEN_IMAGE / $RBT_NODE_IMAGE with dependency caches in the
volumes rbt-maven-cache and rbt-npm-cache.

Options:
  --container   always use the container, even if mvn / npm are installed
EOF
}

test_backend() {
  local use_container=$1
  check_source backend
  if [ "$use_container" = 0 ] && command -v mvn >/dev/null 2>&1; then
    log_info "backend: mvn -B -ntp verify (local Maven)"
    (cd "$RBT_ROOT/backend" && mvn -B -ntp verify)
  else
    require_docker
    log_info "backend: mvn -B -ntp verify in $RBT_MAVEN_IMAGE"
    docker run --rm \
      -v "$RBT_ROOT/backend:/src:ro" \
      -v rbt-maven-cache:/root/.m2 \
      "$RBT_MAVEN_IMAGE" \
      sh -c 'mkdir -p /build && cd /src && tar --exclude=./target -cf - . | tar -C /build -xf - && cd /build && mvn -B -ntp verify'
  fi
}

test_frontend() {
  local use_container=$1
  check_source frontend
  if [ "$use_container" = 0 ] && command -v npm >/dev/null 2>&1; then
    log_info "frontend: npm ci && npm test (local npm)"
    (cd "$RBT_ROOT/frontend" && npm ci --no-audit --no-fund && CI=true npm test)
  else
    require_docker
    log_info "frontend: npm ci && npm test in $RBT_NODE_IMAGE"
    docker run --rm \
      -e CI=true \
      -v "$RBT_ROOT/frontend:/src:ro" \
      -v rbt-npm-cache:/root/.npm \
      "$RBT_NODE_IMAGE" \
      sh -c 'mkdir -p /build && cd /src && tar --exclude=./node_modules --exclude=./dist -cf - . | tar -C /build -xf - && cd /build && npm ci --no-audit --no-fund && npm test'
  fi
}

cmd_test() {
  local component="all" use_container=0 comp failed=""
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_test; return 0 ;;
      --container) use_container=1 ;;
      -*) die "$EXIT_USAGE" "test: unknown option '$1'" ;;
      *) is_component "$1" || die "$EXIT_USAGE" "test: unknown component '$1'"; component=$1 ;;
    esac
    shift
  done
  for comp in $(resolve_components "$component"); do
    case "$comp" in
      db) log_info "db: no tests (stock postgres image) - skipped." ;;
      backend)
        if test_backend "$use_container"; then log_ok "backend tests passed"; else
          log_error "backend tests FAILED"; failed="$failed backend"
        fi
        ;;
      frontend)
        if test_frontend "$use_container"; then log_ok "frontend tests passed"; else
          log_error "frontend tests FAILED"; failed="$failed frontend"
        fi
        ;;
    esac
  done
  if [ -n "$failed" ]; then
    die "$EXIT_FAILURE" "Tests failed for:$failed"
  fi
  log_ok "All tests passed."
}
