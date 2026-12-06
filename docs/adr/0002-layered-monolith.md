# ADR-0002: Layered monolith: one Spring Boot API + one Angular SPA

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
One school, ≤ 2 000 users, one developer, free hosting with 512 MB RAM.

## Decision
A single Spring Boot application with classic layers (controller → service → repository, DTOs and mappers) and a separate static Angular SPA. Packages stay organised by layer, as in the existing code.

## Consequences
Simple to run, deploy and understand. No microservices, no message broker. If the codebase grows a lot, packages can be reorganised by feature without changing the architecture.
