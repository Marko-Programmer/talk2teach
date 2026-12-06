# ADR-0014: Reuse screens from the old prototype

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
`Talk2Teach OLD` has working Angular screens (login, register, teacher list, booking, my appointments, teacher dashboard, slot manager, navbar) but a fake login and an outdated backend contract. The new project's frontend is empty.

## Decision
Continue in the new project. Copy OLD components into the new structure and adapt them to the new API (07 §7). Do not continue the OLD backend; do not start from zero.

## Consequences
Saves roughly 20–30 hours of UI work; the better new backend is kept. OLD is archived after Sprint 4.
