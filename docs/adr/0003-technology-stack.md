# ADR-0003: Technology stack

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
The existing code already uses Java 21, Spring Boot 4, PostgreSQL and Angular 21 with Bootstrap. Marko's skills and portfolio goals (Java backend developer) point the same way.

## Decision
Keep: Java 21, Spring Boot (Web MVC, Data JPA, Validation, **Security**), Lombok, springdoc-openapi, PostgreSQL, Angular 21 standalone + signals, Bootstrap 5.3, Vitest. Add: Flyway, jjwt (or Spring's `NimbusJwtEncoder`), Testcontainers, spring-security-test. Do **not** add Angular Material (Bootstrap already chosen; the old prototype's SCSS fits it).

## Consequences
No new technologies to learn except Spring Security, JWT and Flyway — all valuable for the portfolio.
