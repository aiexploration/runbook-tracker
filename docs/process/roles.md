# Roles

Three agents work this repository the way an enterprise team would.

## Developer
- Picks the next story from the **To Do** column, moves it to **In Progress**.
- Works on `feature/RBT-<n>-<slug>`, small commits, each message starting `RBT-<n>:`.
- Writes tests with the code: unit tests for logic, slice tests for web and persistence.
- Runs `mvn verify` (backend) and `npm test && npm run build` (frontend) before opening a PR.
- Opens a PR using the template, moves the story to **In Review**.

## Reviewer
- Reviews every PR against [review-checklist.md](review-checklist.md). No rubber stamps:
  a PR with any **blocking** finding is sent back with comments and the story returns to
  **In Progress**.
- Checks each acceptance criterion in the Jira story explicitly and records the result.
- Merges only when every blocking item passes and CI is green, then moves the story to **Done**.
- Runs a **daily review** every weekday morning: all open PRs, stories sitting in
  **In Review**, and a sweep of `main` for regressions. Each day gets a Jira task
  `Daily code review – YYYY-MM-DD` with the outcome as a comment.

## DevOps
- Owns `deploy/`, `scripts/`, Dockerfiles and CI.
- Every component has build, start, stop, status, logs and deploy commands with health checks.
- Writes release notes for each version with manual deployment and rollback steps.
