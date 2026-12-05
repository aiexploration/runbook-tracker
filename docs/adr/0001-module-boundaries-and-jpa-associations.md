# ADR 0001: Module boundaries and cross-feature JPA associations

- Status: Accepted
- Date: 2026-12-05
- Raised by: review of RBT-12 (PR #2, finding B-1)

## Context
The backend is a modular monolith, packaged by feature (`runbook`, `team`, `step`, `importer`,
`evidence`, `preference`, `live`). The review checklist said no entity may import another
feature's internals. `Step` has `@ManyToOne` references to `Runbook`, `Phase` and `Team`, which
breaks that rule as written.

The alternative is to hold only ids (`runbookId`, `teamId`, `phaseId`) and fetch display data
through other features' services in batches.

## Decision
1. **Aggregate roots may be referenced across features through JPA associations**, read-only from
   the referencing side: `Step → Runbook`, `Step → Phase`, `Step → Team`. The owning feature still
   controls creation and changes of its own entities, through its service.
2. **Entities never leave the service layer.** Services return DTO records, mapped inside the
   transaction. Controllers see DTOs only.
3. **Cross-feature calls go through the other feature's service**, never its repository. A
   service may accept another feature's aggregate root as a parameter inside one transaction
   (for example the importer passes a new `Runbook` to `StepCatalogService`).
4. Existence checks across features use `requireExists(id)` methods, not entity loads.

## Consequences
- One query (with an entity graph) loads a step with its team and phase. No N+1 queries and no
  hand-written batching code.
- The database already enforces these foreign keys, so the model matches the schema.
- If a feature is ever split into its own service, its associations must become ids. That is
  an accepted cost; nothing suggests it will happen for this product.
- The review checklist is updated to say this.
