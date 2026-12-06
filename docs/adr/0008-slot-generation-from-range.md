# ADR-0008: Teachers generate slots from a time range

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
Creating slots one by one is tedious; recurring schedules are complex. Marko chose range + automatic split for the MVP.

## Decision
`POST /teachers/me/slots/batch` takes date, from, to, slot length, break and classroom, creates up to 30 slots atomically, rejects the whole batch on overlap and supports `dryRun` for preview. Single-slot creation stays available. Recurring templates are PKG-05 and will reuse the same generator.

## Consequences
Teacher opens an afternoon in one step. Generator is a pure function — trivially testable.
