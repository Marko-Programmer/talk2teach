# ADR-0013: Ukrainian UI, English code and docs

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
Users are Ukrainian parents and teachers; the project is also a portfolio for international employers.

## Decision
All user-visible texts (UI, error messages shown to users, privacy notice, runbook in 10 §8) are Ukrainian. Code, identifiers, commits, API messages and this documentation are English. Ukrainian texts live in templates and `error-messages.ts`; no i18n framework in MVP.

## Consequences
Natural for users, readable for recruiters. Adding English UI later means extracting texts into Angular i18n.
