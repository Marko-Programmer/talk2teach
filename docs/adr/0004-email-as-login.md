# ADR-0004: E-mail is the login identifier

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
The current `User` has both `username` and `email`. Parents register themselves and will forget invented usernames; teachers already have e-mails.

## Decision
Remove `username`; `email` (unique, lower-case) is the login. Changing it is an admin action (FR-ADM-06).

## Consequences
One less field to remember and validate; e-mail is already needed for future notifications (PKG-01) and password reset (PKG-02). A parent without e-mail cannot register — acceptable in 2026.
