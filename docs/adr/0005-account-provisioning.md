# ADR-0005: Parents self-register, staff accounts are created by admins

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
The March description had both "register with role choice" and "admin generates logins". Free role choice lets anyone become a "teacher" and see parents' phone numbers. Creating all parent accounts by hand is too much work for the school.

## Decision
Public registration only for role `PARENT`. Teachers and admins are created by an admin with a temporary password and `mustChangePassword = true`. The first admin is created from environment variables on first start.

## Consequences
Safe and still low-effort for the school (≈ 60 teacher accounts once). A fake parent can register, but can only book time — limited by BR-18/BR-19 and visible to teachers. If abuse appears: optional invitation code per class (future ADR).
