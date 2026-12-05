#!/usr/bin/env bash
#
# rbt.sh - single entry point for building, running and releasing Runbook Tracker
# locally with Docker. Run './scripts/rbt.sh --help' or 'rbt.sh <command> --help'.
#
# Works with bash 3.2 (macOS default) and bash 4/5 (Linux).

# shellcheck source-path=SCRIPTDIR
set -euo pipefail

SCRIPT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
RBT_SCRIPTS_VERSION="1.0.0"

# shellcheck source=lib/common.sh
. "$SCRIPT_DIR/lib/common.sh"
# shellcheck source=lib/lifecycle.sh
. "$SCRIPT_DIR/lib/lifecycle.sh"
# shellcheck source=lib/test.sh
. "$SCRIPT_DIR/lib/test.sh"
# shellcheck source=lib/release.sh
. "$SCRIPT_DIR/lib/release.sh"
# shellcheck source=lib/data.sh
. "$SCRIPT_DIR/lib/data.sh"

usage() {
  cat <<EOF
Runbook Tracker operations (rbt.sh $RBT_SCRIPTS_VERSION)

Usage: rbt.sh [--no-color] [--debug] <command> [component] [options]

Components: db | backend | frontend | all  (default: all, dependency order)

Commands:
  build   [component] [--no-cache] [--pull]  Build images for the current version
  start   [component]                        Start in order, wait for health, print URLs
  stop    [component]                        Stop gracefully in reverse order
  restart [component]                        stop + start
  status  [component]                        Table: component, state, health, image, ports
  logs    [component] [-f] [--tail N]        Show / follow container logs
  test    [component] [--container]          backend: mvn -B verify; frontend: npm ci && npm test
  deploy  <version> [--rebuild]              Build + health-gated rolling update, auto-rollback
  rollback                                   Return to the previous version in release history
  history [-n N]                             Show deploy/.release-history
  backup  [--label TEXT]                     pg_dump -> backups/rbt-<timestamp>.sql.gz
  restore <file> [--yes]                     Load a backup (asks for confirmation)
  clean   [component] [--volumes] [--images] Remove containers (and optionally data / images)
  help    [command]                          This help, or help for one command

Global options:
  -h, --help      show help (also: rbt.sh <command> --help)
  -V, --version   show script version and the live application version
  --no-color      disable coloured output (also honours NO_COLOR)
  --debug         verbose logging (RBT_DEBUG=1)

Examples:
  rbt.sh build && rbt.sh start          first run
  rbt.sh logs backend -f                follow backend logs
  rbt.sh deploy 0.2.0                   release 0.2.0, rolls back on failure
  rbt.sh restore backups/rbt-20261204T091500Z.sql.gz

Configuration: deploy/.env (created from deploy/env/.env.example on first run).

Exit codes:
  0 success                  4 health check failed / timed out
  1 general failure          5 deploy failed and was rolled back automatically
  2 usage error              6 rollback failed - manual intervention needed
  3 missing prerequisite (docker, image, source)
EOF
}

command_help() { # <command>
  case "$1" in
    build) help_build ;;
    start) help_start ;;
    stop) help_stop ;;
    restart) help_restart ;;
    status) help_status ;;
    logs) help_logs ;;
    test) help_test ;;
    deploy) help_deploy ;;
    rollback) help_rollback ;;
    history) help_history ;;
    backup) help_backup ;;
    restore) help_restore ;;
    clean) help_clean ;;
    *) usage ;;
  esac
}

on_interrupt() {
  log_warn "Interrupted."
  exit 130
}

main() {
  trap on_interrupt INT TERM
  setup_colour

  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) usage; exit "$EXIT_OK" ;;
      --no-color) export RBT_NO_COLOR=1; setup_colour ;;
      --debug) export RBT_DEBUG=1 ;;
      -V | --version)
        load_env
        echo "rbt.sh $RBT_SCRIPTS_VERSION, Runbook Tracker live version: $RBT_VERSION"
        exit "$EXIT_OK"
        ;;
      -*) usage >&2; die "$EXIT_USAGE" "Unknown option '$1'" ;;
      *) break ;;
    esac
    shift
  done

  [ $# -gt 0 ] || { usage >&2; exit "$EXIT_USAGE"; }
  local cmd=$1
  shift

  # --help on a command needs no configuration; anything else loads deploy/.env.
  case " $cmd $* " in
    " help "* | *" -h "* | *" --help "*) export RBT_VERSION=${RBT_VERSION:-$(current_version)} RBT_VERSION_PINNED=0 ;;
    *) load_env ;;
  esac
  case "$cmd" in
    build) cmd_build "$@" ;;
    start) cmd_start "$@" ;;
    stop) cmd_stop "$@" ;;
    restart) cmd_restart "$@" ;;
    status) cmd_status "$@" ;;
    logs) cmd_logs "$@" ;;
    test) cmd_test "$@" ;;
    deploy) cmd_deploy "$@" ;;
    rollback) cmd_rollback "$@" ;;
    history) cmd_history "$@" ;;
    backup) cmd_backup "$@" ;;
    restore) cmd_restore "$@" ;;
    clean) cmd_clean "$@" ;;
    help) command_help "${1:-}" ;;
    *) usage >&2; die "$EXIT_USAGE" "Unknown command '$cmd'" ;;
  esac
}

main "$@"
