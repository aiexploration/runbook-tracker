# Coding standards

## Java (backend)
- [Google Java Style](https://google.github.io/styleguide/javaguide.html), enforced by
  `google-java-format` through the Spotless Maven plugin. Run `mvn spotless:apply`.
- Package by feature: `com.runbooktracker.<feature>` with `web`, `service`, `domain`,
  `persistence` sub-packages where a feature is big enough to need them.
- DTOs are Java `record`s. Entities never leave the service layer; services map to DTOs inside
  the transaction. Cross-feature JPA associations are allowed for aggregate roots (ADR 0001).
- Constructor injection only; fields `private final`. No field injection, no Lombok.
- `Clock` is injected wherever time matters, so tests control "now".
- Exceptions: throw `NotFoundException` (404), `InvalidRequestException` (400) or a
  `ConflictException` (409) such as `IllegalStepTransitionException`; `GlobalExceptionHandler`
  maps them to `ApiError` with a stable code.

## TypeScript (frontend)
- Google TypeScript style as a base: `const` by default, no `any`, named exports,
  explicit return types on exported functions.
- Feature folders under `src/features/<feature>` own their components, hooks, API calls and
  pure logic. Shared code lives in `src/shared`. A feature never imports another feature's
  internals — only its `index.ts`.
- Pure logic (layout maths, allowed actions, time zones) lives in plain `.ts` files with
  unit tests; components stay thin.
- Colours come from CSS custom properties set by the theme, never hard-coded in components.

## Git
- Branch per story: `feature/RBT-<n>-<slug>`. Commit messages: `RBT-<n>: <imperative summary>`.
- Squash nothing: the history of a story should read as the steps taken.
