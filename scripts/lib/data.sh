#!/usr/bin/env bash
# shellcheck shell=bash
#
# Data commands: backup (pg_dump -> gzip) and restore.

help_backup() {
  cat <<'EOF'
Usage: rbt.sh backup [--label TEXT]

Dump the database with pg_dump (plain SQL, --clean --if-exists, no owners) into
  $RBT_BACKUP_DIR/rbt-<UTC timestamp>[-label].sql.gz   (default dir: backups/)
The db container must be running. The dump is written to a temporary file and
only renamed into place once pg_dump succeeds; a .sha256 checksum is written
next to it. Evidence files (volume rbt-evidence) are not included - see the
operations guide for the volume backup command.
EOF
}

help_restore() {
  cat <<'EOF'
Usage: rbt.sh restore <file.sql.gz|file.sql> [--yes]

Replace the database contents with a backup taken by 'rbt.sh backup'.
  1. asks for confirmation (skip with --yes)
  2. takes a safety backup labelled 'pre-restore'
  3. stops frontend and backend so nothing writes during the restore
  4. loads the dump with psql -v ON_ERROR_STOP=1 (in a single transaction)
  5. starts backend and frontend again if they were running, waiting for health
EOF
}

backup_dir() {
  case "$RBT_BACKUP_DIR" in
    /*) echo "$RBT_BACKUP_DIR" ;;
    *) echo "$RBT_ROOT/$RBT_BACKUP_DIR" ;;
  esac
}

sha256_file() { # <file> -> writes <file>.sha256 when a tool is available
  local f=$1 dir base
  dir=$(dirname "$f")
  base=$(basename "$f")
  if command -v sha256sum >/dev/null 2>&1; then
    (cd "$dir" && sha256sum "$base" >"$base.sha256")
  elif command -v shasum >/dev/null 2>&1; then
    (cd "$dir" && shasum -a 256 "$base" >"$base.sha256")
  fi
}

# do_backup [label] -> prints the backup path on stdout
do_backup() {
  local label=${1:-} dir ts file tmp
  is_running db || die "$EXIT_FAILURE" "db is not running. Start it first: ./scripts/rbt.sh start db"
  dir=$(backup_dir)
  mkdir -p "$dir"
  ts=$(date -u '+%Y%m%dT%H%M%SZ')
  file="$dir/rbt-$ts${label:+-$label}.sql.gz"
  tmp="$file.partial"
  log_info "Backing up database '$RBT_DB_NAME' to ${file#"$RBT_ROOT"/}..."
  if dc exec -T db pg_dump -U "$RBT_DB_USER" -d "$RBT_DB_NAME" \
    --clean --if-exists --no-owner --no-privileges | gzip -c >"$tmp"; then
    mv "$tmp" "$file"
    sha256_file "$file"
    log_ok "Backup written: ${file#"$RBT_ROOT"/} ($(du -h "$file" | awk '{ print $1 }'))"
    echo "$file"
  else
    rm -f "$tmp"
    die "$EXIT_FAILURE" "pg_dump failed; no backup written."
  fi
}

cmd_backup() {
  local label=""
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_backup; return 0 ;;
      --label) [ $# -ge 2 ] || die "$EXIT_USAGE" "backup: --label needs a value"; label=$2; shift ;;
      *) die "$EXIT_USAGE" "backup: unexpected argument '$1'" ;;
    esac
    shift
  done
  case "$label" in
    *[!A-Za-z0-9_-]*) die "$EXIT_USAGE" "backup: label may only contain letters, digits, '-' and '_'" ;;
  esac
  require_docker
  do_backup "$label" >/dev/null
}

cmd_restore() {
  local file="" was_backend=0 was_frontend=0 reader
  while [ $# -gt 0 ]; do
    case "$1" in
      -h | --help) help_restore; return 0 ;;
      -y | --yes) export RBT_ASSUME_YES=1 ;;
      -*) die "$EXIT_USAGE" "restore: unknown option '$1'" ;;
      *) [ -z "$file" ] || die "$EXIT_USAGE" "restore: only one file allowed"; file=$1 ;;
    esac
    shift
  done
  [ -n "$file" ] || die "$EXIT_USAGE" "restore: backup file required (see --help)"
  [ -f "$file" ] || die "$EXIT_USAGE" "restore: file not found: $file"
  case "$file" in
    *.sql.gz) reader="gzip -dc" ; gzip -t "$file" || die "$EXIT_FAILURE" "restore: $file is not a valid gzip file" ;;
    *.sql) reader="cat" ;;
    *) die "$EXIT_USAGE" "restore: expected a .sql.gz or .sql file" ;;
  esac
  if [ -f "$file.sha256" ]; then
    if (cd "$(dirname "$file")" && { sha256sum -c "$(basename "$file").sha256" 2>/dev/null || shasum -a 256 -c "$(basename "$file").sha256"; }) >/dev/null 2>&1; then
      log_ok "Checksum verified."
    else
      die "$EXIT_FAILURE" "restore: checksum mismatch for $file - refusing to restore."
    fi
  fi
  require_docker
  is_running db || die "$EXIT_FAILURE" "db is not running. Start it first: ./scripts/rbt.sh start db"

  log_warn "This REPLACES all data in database '$RBT_DB_NAME' with $file."
  confirm "Restore $file now?" || die "$EXIT_FAILURE" "Aborted by user."
  acquire_lock

  do_backup pre-restore >/dev/null

  is_running frontend && was_frontend=1
  is_running backend && was_backend=1
  # Make sure we can bring the app back before taking it down.
  [ "$was_backend" = 1 ] && ensure_image backend
  [ "$was_frontend" = 1 ] && ensure_image frontend
  [ "$was_frontend" = 1 ] && stop_component frontend
  [ "$was_backend" = 1 ] && stop_component backend

  log_info "Restoring $file into '$RBT_DB_NAME'..."
  # shellcheck disable=SC2086  # reader is "gzip -dc" or "cat"
  if $reader "$file" | dc exec -T db psql -q -v ON_ERROR_STOP=1 --single-transaction \
    -U "$RBT_DB_USER" -d "$RBT_DB_NAME" >/dev/null; then
    log_ok "Database restored."
  else
    die "$EXIT_FAILURE" "Restore failed (transaction rolled back; data unchanged). backend/frontend left stopped. The pre-restore backup is in $(backup_dir)."
  fi

  if [ "$was_backend" = 1 ]; then start_component backend || die "$EXIT_UNHEALTHY" "backend did not become healthy after restore."; fi
  if [ "$was_frontend" = 1 ]; then start_component frontend || die "$EXIT_UNHEALTHY" "frontend did not become healthy after restore."; fi
  log_ok "Restore complete."
}
