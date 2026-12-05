# Runbook Tracker – Operations Guide

How to build, run, release, back up and troubleshoot Runbook Tracker on a single
host (a developer laptop or a small VM) with Docker. Everything goes through one
script: `./scripts/rbt.sh`.

- [Prerequisites](#prerequisites)
- [First run](#first-run)
- [Architecture at a glance](#architecture-at-a-glance)
- [Configuration](#configuration)
- [Command reference](#command-reference)
- [Ports](#ports)
- [Volumes and data](#volumes-and-data)
- [Logs](#logs)
- [Build provenance](#build-provenance)
- [Releases: deploy and rollback](#releases-deploy-and-rollback)
- [Backup and restore](#backup-and-restore)
- [Exit codes](#exit-codes)
- [Troubleshooting](#troubleshooting)

## Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| Docker Engine / Docker Desktop | 24+ | Daemon must be running. 4 GB RAM for Docker is plenty. |
| Docker Compose | v2 plugin (`docker compose`) | Bundled with Docker Desktop. The old `docker-compose` v1 is not supported. |
| bash | 3.2+ | macOS default bash 3.2 works; Linux bash 4/5 works. |
| gzip, awk, tar | any | Present on macOS and every Linux distribution. |
| Java 21 + Maven 3.9, Node 22 | optional | Only for `rbt.sh test` without containers. If missing, tests run in `maven:3.9-eclipse-temurin-21` / `node:22-alpine`. |

Internet access to Docker Hub and Maven Central / npm is needed for the first build.

## First run

```bash
git clone https://github.com/aiexploration/runbook-tracker.git
cd runbook-tracker

./scripts/rbt.sh build          # builds backend + frontend images, pulls postgres
./scripts/rbt.sh start          # db -> backend -> frontend, waits for each health check
open http://localhost:3000      # Linux: xdg-open http://localhost:3000
```

On first use the script copies `deploy/env/.env.example` to `deploy/.env`, which
switches on the `demo` Spring profile, so the timeline shows sample data around
"now". Set `SPRING_PROFILES_ACTIVE=default` in `deploy/.env` for an empty database.
`docker-compose.yml` itself defaults to `default`: demo data is only ever loaded
because the laptop `.env` asks for it.

Shortcuts for muscle memory: `./scripts/start.sh`, `./scripts/stop.sh`,
`./scripts/status.sh` call `rbt.sh start|stop|status` with the same arguments.

## Architecture at a glance

```
 browser ──► :3000  frontend (nginx, non-root)
                     ├─ /            React SPA (index.html fallback)
                     ├─ /api/...     ──► backend:8080
                     └─ /api/v1/runbooks/{id}/stream  (SSE, unbuffered) ──► backend:8080
             :8080  backend  (Spring Boot, user rbt 10001) ──► db:5432
             :5432  db       (postgres:16-alpine)
 network: runbook-tracker_net     volumes: runbook-tracker_db-data, runbook-tracker_evidence
```

Start order is enforced twice: by `depends_on: condition: service_healthy` in
`deploy/docker-compose.yml` and by `rbt.sh start`, which waits for each health check.

| Component | Image | Health check |
|-----------|-------|--------------|
| db | `postgres:16-alpine` | `pg_isready -U $POSTGRES_USER -d $POSTGRES_DB` |
| backend | `runbook-tracker/backend:<version>` | `GET /actuator/health/readiness` (start period 90 s) |
| frontend | `runbook-tracker/frontend:<version>` | `GET /healthz` served by nginx |

## Configuration

All settings live in `deploy/.env` (git-ignored). Every variable, its default and
its meaning is documented in [`deploy/env/.env.example`](../../deploy/env/.env.example).
The most common ones:

| Variable | Default | Purpose |
|----------|---------|---------|
| `SPRING_PROFILES_ACTIVE` | `demo` in `.env.example`, `default` in compose | `demo` loads sample data (laptops only); `default` starts empty |
| `RBT_DB_PASSWORD` | `runbook` | Database password – change it on any shared host |
| `RBT_BIND_ADDRESS` | `127.0.0.1` | Interface for published ports; `0.0.0.0` exposes them to the network |
| `RBT_FRONTEND_HOST_PORT` / `RBT_BACKEND_HOST_PORT` / `RBT_DB_HOST_PORT` | `3000` / `8080` / `5432` | Host ports |
| `RBT_CORS_ORIGINS` | `http://localhost:3000` | Allowed browser origins |
| `RBT_MAX_UPLOAD` | `20MB` | Evidence upload limit (nginx allows 20m) |
| `RBT_JAVA_OPTS` | `-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError` | JVM flags |
| `RBT_HEALTH_TIMEOUT` | `180` | Seconds `rbt.sh` waits for a component to become healthy |
| `RBT_VERSION` | unset | Pins the image tag; normally left unset (see [Releases](#releases-deploy-and-rollback)) |

Variables already exported in your shell override `deploy/.env`, e.g.
`RBT_HEALTH_TIMEOUT=300 ./scripts/rbt.sh start`.

## Command reference

`./scripts/rbt.sh <command> [component] [options]` – component is `db`, `backend`,
`frontend` or `all` (default). `./scripts/rbt.sh <command> --help` prints the details
of any command. Global options: `--no-color`, `--debug`, `--version`.

| Command | What it does | Example |
|---------|--------------|---------|
| `build [component] [--no-cache] [--pull]` | Builds `runbook-tracker/<component>:<version>`; for `db` pulls postgres | `./scripts/rbt.sh build backend` |
| `start [component]` | Starts in dependency order, waits for health, prints URLs. Fails fast (exit 3) if an image is missing and with exit 4 on a health timeout | `./scripts/rbt.sh start` |
| `stop [component]` | Graceful stop in reverse order (frontend → backend → db). Containers and data are kept | `./scripts/rbt.sh stop frontend` |
| `restart [component]` | `stop` + `start` | `./scripts/rbt.sh restart backend` |
| `status [component]` | Table of component, state, health, image, ports + live version. Exit 0 only if all are running and healthy | `./scripts/rbt.sh status` |
| `logs [component] [-f] [--tail N] [--since D]` | Timestamped container logs | `./scripts/rbt.sh logs backend -f` |
| `test [component] [--container]` | `mvn -B verify` in backend, `npm ci && npm test` in frontend | `./scripts/rbt.sh test backend` |
| `deploy <version> [--rebuild] [--yes]` | Builds images for `<version>`, health-gated rolling update, automatic rollback on failure | `./scripts/rbt.sh deploy 0.2.0` |
| `rollback [--yes]` | Returns to the version live before the current one | `./scripts/rbt.sh rollback` |
| `history [-n N]` | Shows `deploy/.release-history` and the live version | `./scripts/rbt.sh history` |
| `backup [--label TEXT]` | `pg_dump` → `backups/rbt-<UTC timestamp>[-label].sql.gz` + `.sha256` | `./scripts/rbt.sh backup --label before-upgrade` |
| `restore <file> [--yes]` | Safety backup, stop app, load dump in one transaction, start app | `./scripts/rbt.sh restore backups/rbt-20261204T091500Z.sql.gz` |
| `clean [component] [--volumes] [--images] [--yes]` | Removes containers (and network). `--volumes` deletes data (asks first); `--images` deletes app images | `./scripts/rbt.sh clean` |

Sample `status` output:

```
COMPONENT  STATE       HEALTH     IMAGE                                PORTS
db         running     healthy    postgres:16-alpine                   127.0.0.1:5432->5432
backend    running     healthy    runbook-tracker/backend:0.2.0        127.0.0.1:8080->8080
frontend   running     healthy    runbook-tracker/frontend:0.2.0       127.0.0.1:3000->80

Deployed version: 0.2.0
```

## Ports

| Host port (default) | Container | Use |
|---------------------|-----------|-----|
| `3000` | frontend:80 | Web UI and the API through nginx – what users open |
| `8080` | backend:8080 | REST API and actuator directly (debugging, Postman) |
| `5432` | db:5432 | psql / IDE database tools |

Ports bind to `127.0.0.1` by default so nothing is exposed to the network. Change
the numbers in `deploy/.env` if they clash with something else on your machine.

## Volumes and data

| Volume | Mounted at | Contents | Removed by |
|--------|-----------|----------|------------|
| `runbook-tracker_db-data` | db:`/var/lib/postgresql/data` | PostgreSQL data | `clean db --volumes`, `clean --volumes` |
| `runbook-tracker_evidence` | backend:`/data/evidence` | Uploaded evidence files | `clean backend --volumes`, `clean --volumes` |

`stop`, `restart`, `deploy`, `rollback` and plain `clean` never touch volumes.

Back up the evidence volume (not covered by `rbt.sh backup`):

```bash
docker run --rm -v runbook-tracker_evidence:/data:ro -v "$PWD/backups":/backup \
  postgres:16-alpine tar -C /data -czf /backup/evidence-$(date -u +%Y%m%dT%H%M%SZ).tar.gz .
# restore (backend stopped):
docker run --rm -v runbook-tracker_evidence:/data -v "$PWD/backups":/backup \
  postgres:16-alpine tar -C /data -xzf /backup/evidence-<timestamp>.tar.gz
```

## Logs

- `./scripts/rbt.sh logs` – last 200 lines of every component with timestamps.
- `./scripts/rbt.sh logs backend -f` – follow one component (Ctrl-C to stop).
- `./scripts/rbt.sh logs --since 15m --tail all` – everything from the last 15 minutes.
- Containers log to Docker's `json-file` driver, rotated at 10 MB × 5 files per container.
- nginx access logs include request and upstream time (`rt=`, `urt=`).
- `./scripts/rbt.sh --debug <command>` makes the script itself log each health poll.

## Build provenance

**Build release images only from commits that passed CI.** On every PR and on
`main`, CI runs `mvn verify` (`ci.yml`), the frontend lint/typecheck/test/build
(`frontend-ci.yml`), the script and config lint (`ops.yml`), and `docker.yml`, which
builds both images and smoke-tests the whole compose stack through nginx.

- Deploy from a commit on `main`, or from a release tag cut from one, whose checks
  are all green. Never deploy from a dirty working tree or an unmerged branch.
- Check before you build: `git status` is clean, then
  `gh pr checks <pr>` or the commit's checks on GitHub are green.
- `rbt.sh deploy <version>` builds from the current checkout. The `VERSION` file
  and the git tag `v<version>` should agree with `<version>`.
- An image tag is never re-used for different code: bump `VERSION` for every
  release. `--rebuild` is for rebuilding the same commit only.

## Releases: deploy and rollback

```bash
./scripts/rbt.sh deploy 0.2.0     # build, rolling update, auto-rollback on failure
./scripts/rbt.sh history          # what is live, what it replaced
./scripts/rbt.sh rollback         # back to the previous version
```

`deploy <version>`:

1. Builds `runbook-tracker/backend:<version>` and `runbook-tracker/frontend:<version>`
   from the current checkout (check out the release tag first). Existing images of
   that tag are re-used unless `--rebuild`.
2. Starts `db` if needed, waits for it, and backs it up to
   `backups/rbt-<timestamp>-pre-deploy-<version>.sql.gz`. If the backup fails the
   deploy stops with nothing changed.
3. Replaces `backend`, waits for its readiness check; then replaces `frontend`, waits.
4. Appends `timestamp|deploy|<version>|<previous>|ok|user` to `deploy/.release-history`.

If a health check fails or times out, every component already switched is put back
on the previous version and the attempt is recorded as `failed-rolled-back`
(exit code 5). If the previous images no longer exist or the rollback itself fails,
the attempt is recorded as `failed` and the script exits with 6 – check
`rbt.sh status` and `rbt.sh logs`, then deploy a known-good version.

Each component restarts once, so on a single host expect a few seconds of downtime
per component; the UI's SSE stream reconnects by itself.

**Which version runs?** `start`/`restart` use, in order: `RBT_VERSION` from the shell
or `deploy/.env` (a pin) → the last successful entry in `deploy/.release-history` →
the `VERSION` file. Leave `RBT_VERSION` unset unless you deliberately want to pin.

> **Rollback does not undo database migrations.** Automatic rollback and
> `rbt.sh rollback` switch images only. Flyway migrations the newer backend has
> already applied stay in the database. The previous version only keeps working if
> those migrations were backward compatible (expand/contract: add, never rename or
> drop in the same release). If it cannot run on the newer schema, or a migration
> must be undone, restore the pre-deploy backup after rolling back:
>
> ```bash
> ./scripts/rbt.sh rollback --yes
> ./scripts/rbt.sh restore backups/rbt-<timestamp>-pre-deploy-<version>.sql.gz --yes
> ```
>
> Restoring loses data written after the backup was taken. `rbt.sh restore`
> takes its own `pre-restore` backup first.

`rollback` switches to the `previous` version of the current history entry. Running
it twice toggles between the two latest versions. Old images are kept until you run
`clean --images`, so rollback works without a rebuild.

## Backup and restore

```bash
./scripts/rbt.sh backup                                   # backups/rbt-20261204T091500Z.sql.gz
./scripts/rbt.sh backup --label before-0.2.0
./scripts/rbt.sh restore backups/rbt-20261204T091500Z.sql.gz        # asks y/N
./scripts/rbt.sh restore backups/rbt-20261204T091500Z.sql.gz --yes  # unattended
```

- Dumps are plain SQL (`pg_dump --clean --if-exists --no-owner --no-privileges`),
  gzipped, written to a `.partial` file first and renamed only on success, with a
  `.sha256` next to each.
- `restore` verifies the checksum if present, takes a `pre-restore` backup, stops
  frontend and backend, loads the dump with `ON_ERROR_STOP` in a single transaction
  (a failed restore leaves the data unchanged), then starts the app again.
- `backups/` is git-ignored. Copy dumps off the machine if they matter.
- Change the location with `RBT_BACKUP_DIR` in `deploy/.env`.

## Exit codes

| Code | Meaning |
|------|---------|
| 0 | Success (for `status`: everything running and healthy) |
| 1 | General failure (`status`: something not running/healthy; tests failed; user aborted) |
| 2 | Usage error (unknown command/option/component, confirmation needed but no TTY) |
| 3 | Missing prerequisite: docker/compose, image not built, source not present |
| 4 | Health check failed or timed out |
| 5 | Deploy failed and was rolled back automatically – stack is on the previous version |
| 6 | Rollback failed or impossible – manual intervention needed |
| 130 | Interrupted (Ctrl-C) |

## Troubleshooting

| Symptom | Likely cause | Fix |
|---------|-------------|-----|
| `Docker daemon is not reachable` | Docker Desktop not running | Start Docker Desktop, wait for "running", retry |
| `Image runbook-tracker/backend:X not found` | Images not built for the version in use | `./scripts/rbt.sh build` (or check `rbt.sh history` / `RBT_VERSION` pin) |
| `Bind for 127.0.0.1:5432 failed: port is already allocated` | Local PostgreSQL or another app uses the port | Change `RBT_DB_HOST_PORT` (or `RBT_FRONTEND_HOST_PORT`/`RBT_BACKEND_HOST_PORT`) in `deploy/.env` |
| backend `Timed out ... health=starting` | Slow first start (Flyway, demo data) on a busy laptop | `RBT_HEALTH_TIMEOUT=300 ./scripts/rbt.sh start backend`; check `logs backend` |
| backend `UNHEALTHY`, logs show `Connection refused` / auth failed to db | Wrong DB credentials, or password changed after the volume was created | Postgres keeps the password from first init: revert `RBT_DB_PASSWORD`, or `clean db --volumes` (data loss) |
| backend logs `FlywayValidateException` / fails after a rollback | Schema migrated by a newer version (rollback does not undo migrations) | Restore the `pre-deploy-<version>` backup taken by that deploy, or deploy the newer version again |
| UI loads but API calls return 502 | backend down or restarting | `./scripts/rbt.sh status`; `./scripts/rbt.sh logs backend` |
| Live timeline does not update | SSE blocked by a proxy/VPN, or backend restarted | Reload the page; check `/api/v1/runbooks/<id>/stream` in browser dev tools – it should stay open |
| Upload fails with 413 | File bigger than 20 MB | Limit is set in `frontend/nginx.conf` (`client_max_body_size`) and `RBT_MAX_UPLOAD` – raise both |
| Container in a restart loop | Crash on startup | `./scripts/rbt.sh logs <component> --tail 200`; `docker inspect` the container |
| `Another rbt.sh operation holds the lock` | A deploy/rollback/restore is running, or one was killed | If nothing is running, `rm -rf deploy/.rbt.lock` |
| `Confirmation required but no terminal is attached` | `restore`, `rollback`, `clean --volumes` run from CI or a pipe | Add `--yes` |
| Need a clean slate | – | `./scripts/rbt.sh backup && ./scripts/rbt.sh clean --volumes --images --yes && ./scripts/rbt.sh build && ./scripts/rbt.sh start` |
