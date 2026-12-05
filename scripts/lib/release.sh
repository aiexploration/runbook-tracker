#!/usr/bin/env bash
# shellcheck shell=bash
#
# Release commands: deploy <version>, rollback, history.
# Rolling update order: backend then frontend, each gated on its health check.
# A failed health check rolls every already-updated component back automatically.

RBT_ROLLING_COMPONENTS="backend frontend"

help_deploy() {
  cat <<'EOF'
Usage: rbt.sh deploy <version> [--rebuild] [--yes]

Release <version> (e.g. 0.2.0) of backend and frontend:
  1. build runbook-tracker/{backend,frontend}:<version> from the current checkout
     (re-uses existing images of that tag unless --rebuild)
  2. make sure db is up and healthy, then back it up to
     backups/rbt-<timestamp>-pre-deploy-<version>.sql.gz (deploy stops if this fails)
  3. rolling update: backend, wait healthy; then frontend, wait healthy
  4. append the release (and the version it replaced) to deploy/.release-history

If a component fails its health check, every component already updated is put
back on the previous version automatically, the attempt is recorded as
failed-rolled-back and the command exits with code 5 (6 if the automatic
rollback also failed - manual action needed).

Rollback (automatic or 'rbt.sh rollback') switches images only. It does NOT undo
Flyway database migrations the new backend applied; if a migration must be
undone, restore the pre-deploy backup: rbt.sh restore backups/<file> --yes.

Each component restarts once, so expect a few seconds of downtime per component
on a single host; open SSE streams reconnect automatically.

Options:
  --rebuild   rebuild images even if <version> already exists locally
  --yes, -y   skip the confirmation when redeploying the version already live
EOF
}

help_rollback() {
  cat <<'EOF'
Usage: rbt.sh rollback [--yes]

Return backend and frontend to the version that was live before the current one
(from deploy/.release-history), with the same health-gated rolling update as
deploy. Running rollback twice toggles between the two most recent versions.
The previous version's images must still exist locally (see 'rbt.sh history').

Database migrations are NOT undone. If the newer version migrated the schema
and the older one cannot run on it, restore the pre-deploy backup that deploy
took: rbt.sh restore backups/rbt-<timestamp>-pre-deploy-<version>.sql.gz
EOF
}

help_history() {
  cat <<'EOF'
Usage: rbt.sh history [-n N]

Show the last N (default 20) entries of deploy/.release-history and the version
currently live.
EOF
}

# rolling_update <version> -> updates RBT_ROLLING_COMPONENTS one by one.
# On failure sets ROLLING_UPDATED to the components already switched (including
# the failing one) and returns EXIT_UNHEALTHY.
ROLLING_UPDATED=""
rolling_update() {
  local v=$1 comp
  ROLLING_UPDATED=""
  for comp in $RBT_ROLLING_COMPONENTS; do
    log_info "Rolling update: $comp -> $(image_name "$comp" "$v")"
    ROLLING_UPDATED="$ROLLING_UPDATED $comp"
    if ! dc_version "$v" up -d --no-deps --no-build "$comp"; then
      log_error "docker compose could not (re)create $comp on $v."
      return "$EXIT_UNHEALTHY"
    fi
    if ! wait_for_healthy "$comp"; then
      return "$EXIT_UNHEALTHY"
    fi
  done
  return 0
}

# revert_components <version> <components...>: put components back on <version>.
revert_components() {
  local v=$1 comp ok=0
  shift
  for comp in "$@"; do
    log_warn "Rolling back $comp -> $(image_name "$comp" "$v")"
    if ! dc_version "$v" up -d --no-deps --no-build "$comp" || ! wait_for_healthy "$comp"; then
      log_error "Automatic rollback of $comp to $v FAILED."
      ok=1
    fi
  done
  return "$ok"
}

images_present() { # <version> -> 0 if backend and frontend images exist
  local comp
  for comp in $RBT_ROLLING_COMPONENTS; do
    image_exists "$(image_name "$comp" "$1")" || return 1
  done
  return 0
}

warn_if_pinned() {
  if [ "$RBT_VERSION_PINNED" = 1 ]; then
    log_warn "RBT_VERSION is pinned (shell or deploy/.env) - later 'start'/'restart' will use that value, not the release history. Remove it from deploy/.env to follow releases."
  fi
}

ensure_db() {
  if [ "$(container_health db)" != "healthy" ]; then
    start_component db || die "$EXIT_UNHEALTHY" "db is not healthy; deployment not started (nothing changed)."
  fi
}

cmd_deploy() {
  local version="" rebuild=0 prev comp rc backup_file
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_deploy; return 0 ;;
      --rebuild) rebuild=1 ;;
      -y | --yes) export RBT_ASSUME_YES=1 ;;
      -*) die "$EXIT_USAGE" "deploy: unknown option '$1'" ;;
      *) [ -z "$version" ] || die "$EXIT_USAGE" "deploy: only one version allowed"; version=$1 ;;
    esac
    shift
  done
  [ -n "$version" ] || die "$EXIT_USAGE" "deploy: version required, e.g. 'rbt.sh deploy 0.2.0' (see --help)"
  valid_version "$version" || die "$EXIT_USAGE" "deploy: '$version' is not a valid version (expected MAJOR.MINOR.PATCH[-suffix])"
  require_docker
  acquire_lock

  prev=$(current_version)
  log_info "Deploying $version (currently live: $prev)"
  if [ "$version" = "$prev" ] && is_running backend; then
    confirm "$version is already the live version. Redeploy it?" || die "$EXIT_FAILURE" "Aborted by user."
  fi

  # 1. Images
  for comp in $RBT_ROLLING_COMPONENTS; do
    if [ "$rebuild" = 0 ] && image_exists "$(image_name "$comp" "$version")"; then
      log_info "Re-using existing image $(image_name "$comp" "$version")"
    else
      build_component "$comp" "$version" || die "$EXIT_FAILURE" "Build of $comp $version failed; nothing deployed."
    fi
  done

  # 2. Database up, then a backup: rollback restores images, not schema changes.
  ensure_db
  backup_file=$(do_backup "pre-deploy-$version") \
    || die "$EXIT_FAILURE" "Pre-deploy backup failed; nothing deployed."
  backup_file=${backup_file#"$RBT_ROOT"/}

  # 3. Rolling update
  if rolling_update "$version"; then
    record_release deploy "$version" "$prev" ok
    export RBT_VERSION=$version
    log_ok "Deployed $version (previous: $prev). Roll back with: ./scripts/rbt.sh rollback"
    log_info "Pre-deploy backup: $backup_file (restore it if $version's database migrations must be undone)."
    warn_if_pinned
    print_urls
    return 0
  fi

  # 4. Automatic rollback
  log_error "Deployment of $version failed its health check."
  if [ "$prev" = "$version" ] || ! images_present "$prev"; then
    record_release deploy "$version" "$prev" failed
    die "$EXIT_ROLLBACK_FAILED" "Cannot roll back automatically: images for previous version '$prev' are not available. Fix forward or run 'rbt.sh deploy <known-good-version>'."
  fi
  # shellcheck disable=SC2086  # ROLLING_UPDATED is a list of component names
  if revert_components "$prev" $ROLLING_UPDATED; then
    record_release deploy "$version" "$prev" failed-rolled-back
    rc=$EXIT_ROLLED_BACK
    log_warn "Rolled back to $prev; the stack is healthy on the previous version."
    log_warn "If $version applied Flyway migrations before failing, the schema is NOT rolled back. Restore $backup_file if $prev cannot run on it."
  else
    record_release deploy "$version" "$prev" failed
    rc=$EXIT_ROLLBACK_FAILED
    log_error "Automatic rollback to $prev failed - manual intervention required (rbt.sh status / logs)."
  fi
  return "$rc"
}

cmd_rollback() {
  local current target
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_rollback; return 0 ;;
      -y | --yes) export RBT_ASSUME_YES=1 ;;
      *) die "$EXIT_USAGE" "rollback: unexpected argument '$1' (see --help)" ;;
    esac
    shift
  done
  require_docker
  acquire_lock

  current=$(current_version)
  target=$(previous_version)
  [ -n "$target" ] || die "$EXIT_FAILURE" "No previous release in deploy/.release-history - nothing to roll back to."
  [ "$target" != "$current" ] || die "$EXIT_FAILURE" "Previous release equals current ($current) - nothing to roll back."
  images_present "$target" \
    || die "$EXIT_PREREQ" "Images for $target are missing locally. Rebuild them from that git tag: git checkout v$target && ./scripts/rbt.sh deploy $target"

  confirm "Roll back from $current to $target?" || die "$EXIT_FAILURE" "Aborted by user."
  ensure_db
  if rolling_update "$target"; then
    record_release rollback "$target" "$current" ok
    export RBT_VERSION=$target
    log_ok "Rolled back to $target (from $current)."
    warn_if_pinned
    print_urls
    return 0
  fi
  record_release rollback "$target" "$current" failed
  die "$EXIT_ROLLBACK_FAILED" "Rollback to $target failed its health check - manual intervention required (rbt.sh status / logs)."
}

cmd_history() {
  local n=20
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_history; return 0 ;;
      -n) [ $# -ge 2 ] || die "$EXIT_USAGE" "history: -n needs a value"; n=$2; shift ;;
      *) die "$EXIT_USAGE" "history: unexpected argument '$1'" ;;
    esac
    shift
  done
  if [ ! -f "$RBT_HISTORY_FILE" ]; then
    log_info "No releases recorded yet (deploy/.release-history does not exist)."
  else
    printf '%-21s %-9s %-14s %-14s %-19s %s\n' TIMESTAMP ACTION VERSION PREVIOUS RESULT USER
    grep -v '^#' "$RBT_HISTORY_FILE" | tail -n "$n" \
      | awk -F'|' '{ printf "%-21s %-9s %-14s %-14s %-19s %s\n", $1, $2, $3, $4, $5, $6 }' || true
  fi
  printf '\nLive version: %s\n' "$(current_version)"
}
