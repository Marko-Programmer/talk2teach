# 03 — Domain Model

This is the **only** place where entities and fields are defined. Business rules referenced here (`BR-nn`) live in [02](02-requirements.md). Differences from the code as of 2026-03-31 are listed in [06 §6 Gap analysis](06-backend-guide.md#6-gap-analysis-of-the-current-code).

## 1. Overview

```mermaid
erDiagram
    USERS ||--o| PARENT_PROFILES : "has (role PARENT)"
    USERS ||--o| TEACHER_PROFILES : "has (role TEACHER)"
    PARENT_PROFILES ||--|{ CHILDREN : "1..10"
    TEACHER_PROFILES ||--|{ TEACHER_SUBJECTS : "1..10"
    TEACHER_PROFILES ||--|{ TEACHER_CLASSROOMS : "1..5"
    TEACHER_PROFILES ||--o{ TIME_SLOTS : offers
    TIME_SLOTS ||--o{ MEETINGS : "booked by (max 1 PLANNED)"
    PARENT_PROFILES |o--o{ MEETINGS : books
    CHILDREN |o--o{ MEETINGS : "is about"
    USERS ||--o{ ADMIN_ACTIONS : performs

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar phone
        varchar role
        boolean active
        boolean must_change_password
        int failed_login_count
        timestamp locked_until
        timestamp privacy_accepted_at
        timestamp last_login_at
        timestamp created_at
        timestamp updated_at
    }
    PARENT_PROFILES {
        bigint id PK
        bigint user_id FK,UK
    }
    CHILDREN {
        bigint id PK
        bigint parent_id FK
        varchar full_name
        varchar class_group
    }
    TEACHER_PROFILES {
        bigint id PK
        bigint user_id FK,UK
        varchar homeroom_class UK "nullable"
    }
    TEACHER_SUBJECTS {
        bigint teacher_id FK
        varchar subject
    }
    TEACHER_CLASSROOMS {
        bigint teacher_id FK
        varchar classroom
    }
    TIME_SLOTS {
        bigint id PK
        bigint teacher_id FK
        timestamp start_at
        timestamp end_at
        varchar classroom
        varchar status
        bigint version
        timestamp created_at
    }
    MEETINGS {
        bigint id PK
        bigint slot_id FK
        bigint parent_id FK "nullable after erasure"
        bigint child_id FK "nullable after erasure"
        varchar child_name_snapshot
        varchar class_group_snapshot
        text message
        varchar status
        varchar cancelled_by
        varchar cancel_reason
        timestamp cancelled_at
        timestamp created_at
    }
    ADMIN_ACTIONS {
        bigint id PK
        bigint actor_id FK
        varchar action
        varchar target
        text details
        timestamp created_at
    }
```

Design decisions:
- **One `users` table + role-specific profile tables.** Login data is the same for everybody; profile data differs. Admins have no profile table (the old `admin_profiles` had no fields).
- **Teacher subjects and classrooms are value collections** (`@ElementCollection`) — no own identity, edited as a whole.
- **Meeting stores a snapshot of the child's name and class** at booking time, so the teacher's history stays correct after the yearly rollover or after a parent is erased.
- **Slot has a `status` instead of `isBooked`** and an optimistic-lock `version` ([ADR-0007](adr/0007-slot-status-and-locking.md)).
- IDs are `bigint` identity; timestamps are school-local `timestamp` ([ADR-0009](adr/0009-school-local-time.md)).

## 2. Data dictionary

Types: `string(n)` = `varchar(n)`; `ts` = `timestamp` (school-local). "Req" = NOT NULL.

### 2.1 `users`

| Field | Type | Req | Description / rules |
|---|---|---|---|
| id | bigint | ✔ | PK, identity |
| email | string(254) | ✔ | Login. Unique, lower-case (BR-01) |
| password_hash | string(100) | ✔ | BCrypt hash (BR-03). Never returned by the API |
| full_name | string(100) | ✔ | BR-02 |
| phone | string(13) | parents | `+380XXXXXXXXX` (BR-02) |
| role | string(10) | ✔ | `ADMIN` \| `TEACHER` \| `PARENT` |
| active | boolean | ✔ | Default `true`. `false` = deactivated (BR-25, BR-26) |
| must_change_password | boolean | ✔ | Default `false`; `true` after admin create/reset (BR-08) |
| failed_login_count | int | ✔ | Default 0; reset on success (BR-07) |
| locked_until | ts |  | Login blocked until this time (BR-07) |
| privacy_accepted_at | ts | parents | When the privacy notice was accepted (FR-AUTH-01) |
| last_login_at | ts |  | Informational, shown to admin |
| created_at / updated_at | ts | ✔ | Set by the application |

### 2.2 `parent_profiles`

| Field | Type | Req | Description |
|---|---|---|---|
| id | bigint | ✔ | PK |
| user_id | bigint | ✔ | FK → users, unique, `ON DELETE CASCADE` |

### 2.3 `children`

| Field | Type | Req | Description |
|---|---|---|---|
| id | bigint | ✔ | PK |
| parent_id | bigint | ✔ | FK → parent_profiles, `ON DELETE CASCADE` |
| full_name | string(100) | ✔ | BR-04 |
| class_group | string(5) | ✔ | e.g. `7-А` (BR-05) |

### 2.4 `teacher_profiles`, `teacher_subjects`, `teacher_classrooms`

| Field | Type | Req | Description |
|---|---|---|---|
| teacher_profiles.id | bigint | ✔ | PK |
| teacher_profiles.user_id | bigint | ✔ | FK → users, unique |
| teacher_profiles.homeroom_class | string(5) |  | BR-05; unique among active teachers (BR-09) — enforced in the service |
| teacher_subjects.subject | string(50) | ✔ | e.g. `Математика`. 1–10 per teacher. PK (teacher_id, subject) |
| teacher_classrooms.classroom | string(20) | ✔ | e.g. `214`, `Спортзал`. 1–5 per teacher. PK (teacher_id, classroom) |

### 2.5 `time_slots`

| Field | Type | Req | Description |
|---|---|---|---|
| id | bigint | ✔ | PK |
| teacher_id | bigint | ✔ | FK → teacher_profiles |
| start_at | ts | ✔ | Slot start (BR-11) |
| end_at | ts | ✔ | `end_at > start_at`, length 5–60 min (BR-10) |
| classroom | string(20) | ✔ | One of the teacher's classrooms (BR-14) |
| status | string(10) | ✔ | `AVAILABLE` \| `BOOKED` \| `CLOSED` (§3.1) |
| version | bigint | ✔ | JPA `@Version` (BR-21) |
| created_at | ts | ✔ | |

Indexes: `(teacher_id, start_at)`; `(status, start_at)`.

### 2.6 `meetings`

| Field | Type | Req | Description |
|---|---|---|---|
| id | bigint | ✔ | PK |
| slot_id | bigint | ✔ | FK → time_slots |
| parent_id | bigint |  | FK → parent_profiles, `ON DELETE SET NULL` (BR-28) |
| child_id | bigint |  | FK → children, `ON DELETE SET NULL` (BR-28) |
| child_name_snapshot | string(100) | ✔ | Child's name at booking time |
| class_group_snapshot | string(5) | ✔ | Child's class at booking time |
| message | string(500) |  | BR-20 |
| status | string(10) | ✔ | `PLANNED` \| `COMPLETED` \| `CANCELLED` (§3.2) |
| cancelled_by | string(10) |  | `PARENT` \| `TEACHER` \| `ADMIN` \| `SYSTEM`; set iff status = CANCELLED |
| cancel_reason | string(300) |  | Required when `cancelled_by = TEACHER` (BR-23) |
| cancelled_at | ts |  | |
| created_at | ts | ✔ | |

Constraints:
- **Partial unique index** `ux_meetings_slot_planned ON meetings(slot_id) WHERE status = 'PLANNED'` — the database itself guarantees max one active meeting per slot (second line of defence for BR-21).
- Indexes: `(parent_id, status)`, `(slot_id)`.

### 2.7 `admin_actions` (S)

Simple audit trail of admin operations: who, what, to whom, when.

| Field | Type | Req | Description |
|---|---|---|---|
| id | bigint | ✔ | PK |
| actor_id | bigint | ✔ | FK → users (admin) |
| action | string(30) | ✔ | `CREATE_USER`, `RESET_PASSWORD`, `DEACTIVATE`, `REACTIVATE`, `CHANGE_EMAIL`, `DELETE_PARENT`, `ROLLOVER` |
| target | string(100) |  | e.g. `user:42` or `year:2027/2028` |
| details | text |  | Short JSON, **no passwords** |
| created_at | ts | ✔ | |

## 3. State machines

### 3.1 Time slot

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE : teacher creates
    AVAILABLE --> BOOKED : parent books (BR-16)
    BOOKED --> AVAILABLE : parent cancels, slot still in future (BR-22)
    BOOKED --> CLOSED : teacher/admin cancels (BR-23, BR-25)
    BOOKED --> CLOSED : parent cancels, slot already started (BR-22)
    AVAILABLE --> CLOSED : teacher deactivated (BR-25)
    AVAILABLE --> [*] : teacher deletes (BR-15)
```

- A slot that has passed but stayed `AVAILABLE` is simply not shown to parents (filter `start_at > now + 2h`). No job is needed for that.
- `BOOKED` stays `BOOKED` after the meeting is completed (history).

### 3.2 Meeting

```mermaid
stateDiagram-v2
    [*] --> PLANNED : parent books
    PLANNED --> COMPLETED : scheduler, slot.end_at < now (BR-24)
    PLANNED --> CANCELLED : parent (BR-22) / teacher with reason (BR-23) / admin or system (BR-25, BR-26)
    COMPLETED --> [*]
    CANCELLED --> [*]
```

`COMPLETED` and `CANCELLED` are final.

## 4. Enums

| Enum | Values | UI label (uk) |
|---|---|---|
| `Role` | `ADMIN`, `TEACHER`, `PARENT` | Адміністратор, Вчитель, Батьки |
| `SlotStatus` | `AVAILABLE`, `BOOKED`, `CLOSED` | Вільний, Заброньований, Закритий |
| `MeetingStatus` | `PLANNED`, `COMPLETED`, `CANCELLED` | Заплановано, Відбулася, Скасовано |
| `CancelledBy` | `PARENT`, `TEACHER`, `ADMIN`, `SYSTEM` | вами / вчителем / адміністрацією / системою |

## 5. Defaults and configuration values

Business numbers live in `application.yml` under `talk2teach.*` so the school can change them without code changes.

| Key | Default | Rule |
|---|---|---|
| `talk2teach.timezone` | `Europe/Kyiv` | ADR-0009 |
| `talk2teach.booking.min-lead-time` | `2h` | BR-16 |
| `talk2teach.booking.max-planned-per-parent` | `10` | BR-19 |
| `talk2teach.slots.max-days-ahead` | `60` | BR-11 |
| `talk2teach.slots.max-per-batch` | `30` | BR-12 |
| `talk2teach.slots.min-length` / `max-length` | `5m` / `60m` | BR-10 |
| `talk2teach.security.jwt-ttl` | `8h` | BR-06 |
| `talk2teach.security.max-failed-logins` / `lock-duration` | `5` / `15m` | BR-07 |
| `talk2teach.school.last-grade` | `11` | BR-27 |
| `talk2teach.scheduler.complete-meetings-cron` | every 15 min | BR-24 |
