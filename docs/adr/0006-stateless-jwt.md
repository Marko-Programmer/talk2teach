# ADR-0006: Stateless JWT authentication with BCrypt

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
SPA + REST API on different origins, free hosting that sleeps (in-memory sessions would be lost), portfolio value of a standard approach.

## Decision
Spring Security resource-server style filter validating an HS256 JWT (8 h TTL) sent as `Bearer`. No refresh token in MVP. Passwords hashed with BCrypt. On each request the user's `active` flag is checked so deactivation is immediate.

## Consequences
Simple and stateless. Users re-login after 8 h — fine for this usage. Token in `localStorage` is an accepted XSS trade-off (see 08 §2); refresh tokens in httpOnly cookies are PKG-11.
