# ADR-0007: Slot status enum + optimistic locking + partial unique index

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
`isBooked` boolean can't express a slot closed by a teacher's cancellation, and check-then-set without locking allows two parents to book the same slot (GAP-08).

## Decision
`TimeSlot.status` = `AVAILABLE | BOOKED | CLOSED` with JPA `@Version`. Additionally the DB has `UNIQUE (slot_id) WHERE status = 'PLANNED'` on meetings. Lock failures and index violations map to `409 SLOT_NOT_AVAILABLE`.

## Consequences
Correct under concurrency with no pessimistic locks; two independent safety nets. A cancelled meeting frees the slot for a new booking, which the partial index allows.
