# ADR-0009: Store and exchange school-local time

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
All users are in one school in one time zone; the existing code uses `LocalDateTime`. Mixing UTC and local time in a small app causes more bugs than it prevents.

## Decision
Timestamps are school-local `LocalDateTime` / `timestamp` (zone from `talk2teach.timezone`, default `Europe/Kyiv`). The JVM and the DB session use that zone. All "now" comes from an injected `Clock` with that zone. The API exchanges local date-times without offset.

## Consequences
Simple and readable. DST transitions at night do not affect school hours. If the system ever serves several time zones, migrate to `timestamptz` + `Instant` (new ADR).
