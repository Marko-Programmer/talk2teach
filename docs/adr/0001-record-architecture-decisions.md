# ADR-0001: Record architecture decisions

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
Decisions made while the project was paused for months were lost; the reasons behind the March 2026 rewrite had to be reconstructed from code.

## Decision
Every significant decision is written as a short ADR in `docs/adr/` using [template.md](template.md). ADRs are never edited after acceptance except for status; a changed decision gets a new ADR that *supersedes* the old one.

## Consequences
Small overhead per decision; future maintainers (and Marko in a year) understand *why*. Good portfolio signal.
