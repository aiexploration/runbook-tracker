# Strict review checklist

Items marked **[B]** are blocking: a PR does not merge until they pass.

## Scope and acceptance
- [B] Every acceptance criterion in the Jira story is met, and the reviewer has checked each one.
- [B] The PR changes only what the story needs. Unrelated refactors go in their own story.
- [B] Branch is `feature/RBT-<n>-<slug>`; every commit message starts with `RBT-<n>:`.

## Design (SOLID)
- [B] Single responsibility: controllers only map HTTP; services hold use cases;
  domain types hold rules; repositories only persist.
- [B] Open/closed: new behaviour plugs in (new parser, new rule, new storage) without
  editing existing switch statements.
- [B] Dependencies point inwards: web → service → domain. Cross-feature calls go through the other
  feature's service, never its repository. Entities may reference another feature's aggregate
  root by JPA association (see ADR 0001).
- [B] Entities never leave the service layer: services return DTO records mapped inside the
  transaction; controllers never import entities.
- No business logic in JPA entities beyond invariants.
- Interfaces exist where there are, or will clearly be, two implementations — not by reflex.

## Code quality (Google style)
- [B] Backend formatted with google-java-format (`mvn spotless:check` passes).
- [B] Frontend passes `npm run lint` and `npm run typecheck` with no warnings.
- Names say what things are; no abbreviations beyond common ones (id, dto, url).
- Methods short enough to read at once; no boolean flag parameters that switch behaviour.
- Public classes and non-obvious methods have Javadoc / TSDoc explaining *why*.
- No commented-out code, no `System.out`, no `console.log`.

## Correctness and safety
- [B] Input validated at the boundary (Bean Validation on request DTOs, file size/type on upload).
- [B] Errors return the standard `ApiError` body with a stable `code`; no stack traces to clients.
- [B] Time is taken from the injected `Clock`, never `Instant.now()` directly.
- [B] SQL only through JPA/parameterised queries. Schema changes only through Flyway.
- Concurrency: status changes use optimistic locking (`@Version`).

## Tests
- [B] New logic has unit tests, including at least one failure path.
- [B] New endpoints have a `@WebMvcTest` covering success, validation failure and not-found.
- [B] `mvn verify` and `npm test` pass locally and in CI.
- Tests are named for behaviour (`completingAfterPlannedEndMarksLate`), arrange/act/assert.

## Operations
- New config has a default and is documented in `deploy/env/.env.example`.
- Logs at INFO tell an operator what happened; no personal data in logs.
- Release notes updated when behaviour or deployment changes.
