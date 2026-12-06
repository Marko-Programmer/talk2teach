# 04 — Architecture

## 1. System context

```mermaid
flowchart LR
    P([Parent<br/>phone / PC]) -->|HTTPS| SPA
    T([Teacher<br/>PC / phone]) -->|HTTPS| SPA
    A([Admin<br/>school staff]) -->|HTTPS| SPA
    subgraph Cloud["Free hosting (ADR-0012)"]
        SPA["Angular SPA<br/>Cloudflare Pages"]
        API["Spring Boot REST API<br/>Render (Docker)"]
        DB[("PostgreSQL<br/>Neon")]
    end
    SPA -->|REST + JWT| API
    API -->|JDBC / TLS| DB
    GH["GitHub Actions"] -->|deploy| SPA
    GH -->|deploy hook| API
    GH -->|daily pg_dump| BK[("Encrypted backup<br/>artifact")]
    MAIL["SMTP provider<br/>(PKG-01)"] -.-> P
    API -.-> MAIL
```

- **Modular layered monolith** ([ADR-0002](adr/0002-layered-monolith.md)): one Spring Boot application, one database, one SPA. A school with ≤ 2 000 users needs nothing more.
- The SPA is static files; all logic and all checks live in the API. The frontend repeats validation only for user convenience.

## 2. Backend layers

```mermaid
flowchart TB
    C["Controller<br/>HTTP, validation (@Valid), status codes"] --> S
    SEC["Security<br/>JWT filter, CurrentUser, @PreAuthorize"] --> C
    S["Service<br/>business rules BR-xx, transactions"] --> R["Repository<br/>Spring Data JPA"]
    S --> M["Mapper<br/>Entity ↔ DTO"]
    R --> E["Entity (model)"]
    S --> CLK["Clock<br/>(injected, testable time)"]
    SCH["Scheduler<br/>complete meetings"] --> S
    EX["GlobalExceptionHandler<br/>→ ErrorResponse"] -.-> C
```

| Layer | Responsibility | Must **not** |
|---|---|---|
| Controller | Map HTTP ↔ DTO, `@Valid`, choose status code | Contain business rules; accept a user id for "me" operations |
| Security | Authenticate token, expose `CurrentUser` (id, role) | Query business data |
| Service | Enforce BR-xx, ownership checks, transactions | Return entities to controllers |
| Mapper | Pure conversion | Access repositories |
| Repository | Queries | Contain logic beyond queries |
| Scheduler | Trigger time-based transitions | Contain logic (delegates to a service) |

Package layout and coding rules: [06 Backend guide](06-backend-guide.md).

## 3. Frontend structure

```mermaid
flowchart TB
    subgraph core
        AUTH[AuthStore<br/>token, current user]
        INT[HTTP interceptors<br/>JWT, errors]
        GRD[Guards<br/>auth, role, password-change]
        API[API services<br/>one per resource]
    end
    subgraph features
        F1[auth: login, register, change-password]
        F2[parent: teachers, booking, my-meetings, profile]
        F3[teacher: journal, slots, profile]
        F4[admin: users, create-staff, rollover]
    end
    subgraph shared
        UI[components, pipes, validators]
    end
    features --> core
    features --> shared
```

Details: [07 Frontend guide](07-frontend-guide.md).

## 4. Key flows

### 4.1 Login

```mermaid
sequenceDiagram
    actor U as User
    participant SPA
    participant API
    participant DB
    U->>SPA: e-mail + password
    SPA->>API: POST /auth/login
    API->>DB: find user by e-mail
    alt locked or inactive or wrong password
        API->>DB: failed_login_count++ (maybe set locked_until)
        API-->>SPA: 401 INVALID_CREDENTIALS / 423 ACCOUNT_LOCKED
    else ok
        API->>DB: reset counter, last_login_at = now
        API-->>SPA: 200 {token, expiresAt, user}
        SPA->>SPA: store token, route by role / mustChangePassword
    end
```

### 4.2 Booking a slot (the critical path)

```mermaid
sequenceDiagram
    actor P as Parent
    participant SPA
    participant API as MeetingService
    participant DB
    P->>SPA: choose slot, child, message
    SPA->>API: POST /meetings {slotId, childId, message}
    API->>DB: load slot (with version), child, parent
    API->>API: BR-16 status/lead time, BR-17 child owner,<br/>BR-18 same teacher same day, BR-19 limit
    API->>DB: slot.status = BOOKED (version check)<br/>insert meeting PLANNED
    alt version changed or unique index violated
        DB-->>API: OptimisticLock / constraint error
        API-->>SPA: 409 SLOT_NOT_AVAILABLE
        SPA->>P: "Цей час щойно зайняли" + refresh slots
    else committed
        API-->>SPA: 201 MeetingResponse
        SPA->>P: success, go to "My meetings"
    end
```

### 4.3 Slot generation

```mermaid
flowchart LR
    A[date, from, to,<br/>length, break, classroom] --> B{BR-10, BR-11,<br/>BR-12, BR-14 ok?}
    B -- no --> X[400 with field errors]
    B -- yes --> C["compute slots<br/>start = from + k × (length + break)"]
    C --> D{overlap with<br/>existing slots? BR-13}
    D -- yes --> Y[409 SLOT_OVERLAP<br/>+ conflicting times]
    D -- no --> E[save all in one transaction]
    E --> F[201 list of slots]
```

The same computation runs in "preview" mode (`dryRun=true`) so the teacher sees the slots before saving.

### 4.4 Scheduled jobs

| Job | Schedule | Action |
|---|---|---|
| Complete meetings | every 15 min | `PLANNED` with `slot.end_at < now` → `COMPLETED` (BR-24) |
| Backup | daily 02:30 (GitHub Actions) | `pg_dump` → encrypted artifact ([10](10-devops.md)) |

Free hosting may sleep; the completion job therefore also runs **on startup**, and read endpoints never rely on it being exact (status is derived consistently because the query is idempotent).

## 5. Cross-cutting concerns

| Concern | Solution |
|---|---|
| Errors | One `ErrorResponse` format with a machine-readable `code` ([05 §2](05-api-contract.md#2-error-format)) |
| Time | Injected `java.time.Clock` with zone from config; never `LocalDateTime.now()` without clock ([ADR-0009](adr/0009-school-local-time.md)) |
| Concurrency | Optimistic locking on slots + partial unique index ([ADR-0007](adr/0007-slot-status-and-locking.md)) |
| Validation | Bean Validation on DTOs (format), services (business rules) |
| Logging | SLF4J, request id via MDC, no personal data ([08](08-security-and-privacy.md)) |
| API docs | springdoc-openapi, Swagger UI enabled only outside production or behind admin |
| Configuration | `application.yml` + environment variables; secrets only in env ([10](10-devops.md)) |

## 6. Extension points

The model is prepared so that packages in [12](12-roadmap.md) do not require redesign:

| Future feature | Where it plugs in |
|---|---|
| E-mail notifications (PKG-01) | Domain events `MeetingBooked`, `MeetingCancelled` published by `MeetingService` → async listener sending mail |
| Online meetings (PKG-03) | `time_slots.location_type` + `meeting_url`; classroom becomes optional |
| Recurring schedule (PKG-05) | New `schedule_templates` table; a job generates slots using the existing generator |
| Reports (PKG-08, PKG-09) | Read-only queries over `meetings`; no model change |
