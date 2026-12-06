# ADR-0011: Flyway owns the database schema

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
`ddl-auto=update` silently changes production schemas, can't create partial indexes or data migrations, and gives no history.

## Decision
Schema in versioned SQL files `db/migration/V###__*.sql`; Hibernate runs with `ddl-auto=validate`. The old test databases are discarded; `V001` creates the schema from scratch.

## Consequences
Predictable production changes, reviewable SQL, partial unique index possible. Slight extra work per entity change.
