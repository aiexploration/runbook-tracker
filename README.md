# Runbook Tracker

Live tracking for multi-day runbooks: about 100 steps, 10–15 teams, 3 days.
A rule engine derives each step's display status every minute, the timeline and
checklist update live over Server-Sent Events, and owners move steps through
Start → Complete / Postpone / Failed (or Skip) from the timeline itself.

| Component  | Tech                                         | Port (local) |
|------------|----------------------------------------------|--------------|
| `backend`  | Java 21, Spring Boot 3, Spring Data JPA, Flyway | 8080      |
| `frontend` | React 18, TypeScript, Vite, TanStack Query, served by nginx | 3000 |
| `db`       | PostgreSQL 16                                | 5432         |

## Quick start (local, Docker)

```bash
./scripts/rbt.sh build all     # build images
./scripts/rbt.sh start all     # start db, backend, frontend (waits for health)
open http://localhost:3000
./scripts/rbt.sh stop all
```

`./scripts/rbt.sh --help` lists every command (status, logs, test, deploy, rollback,
backup, restore, clean); see the [operations guide](docs/operations/operations-guide.md).

The `demo` profile is on by default locally: it loads `samples/runbook-sample.csv`
with times placed around "now", so the timeline has live data straight away.

## Releases

- [v0.1.0 release notes](docs/release-notes/v0.1.0.md): what's in it, and how to deploy, verify, stop and roll back locally.

## Repository layout

```
backend/    Spring Boot service (package-by-feature, see docs/architecture.md)
frontend/   React app (feature folders under src/features)
deploy/     docker-compose and environment files
scripts/    DevOps scripts: build, start, stop, status, logs, deploy, backup
samples/    Example runbook import files (CSV and Excel)
docs/       Architecture, standards, review checklist, release notes
```

## Process

Work is tracked in Jira project **RBT** (Kanban). Every story has its own
`feature/RBT-<n>-<slug>` branch, a pull request, and a strict review against
[`docs/process/review-checklist.md`](docs/process/review-checklist.md) before it
merges to `main`. See [`docs/process/roles.md`](docs/process/roles.md).
