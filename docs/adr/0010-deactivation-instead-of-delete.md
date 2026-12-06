# ADR-0010: Deactivate users instead of deleting them

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
Hard delete fails on foreign keys (GAP-18) and destroys teachers' meeting history. But parents have a right to have their data erased.

## Decision
Default admin action is **deactivate** (`active = false`, future meetings cancelled, login blocked, reversible). Separate explicit **erase** for parents (FR-ADM-09) deletes profile and children and anonymises past meetings using snapshots.

## Consequences
History stays consistent; privacy requests are still honoured.
