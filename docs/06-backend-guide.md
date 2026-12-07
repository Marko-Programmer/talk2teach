# 06 — Backend Guide

How the Spring Boot application is organised and the rules for writing code in it. Entities: [03](03-domain-model.md). Endpoints: [05](05-api-contract.md).

## 1. Project layout

```
backend/                                  (today: talk2teach/ — renamed in Sprint 1)
├── pom.xml
├── Dockerfile
└── src/
    ├── main/java/com/marko/talk2teach/
    │   ├── Talk2teachApplication.java
    │   ├── config/        AppProperties (talk2teach.*), ClockConfig, OpenApiConfig, CorsConfig
    │   ├── security/      SecurityConfig, JwtConfig, JwtService, CurrentUserJwtConverter (JWT → CurrentUser), CurrentUser, PasswordChangeFilter, SecurityErrorHandler, AdminBootstrap, PasswordPolicy (BR-03), TemporaryPasswords (BR-08)
    │   ├── controller/    AuthController, ParentController, TeacherController, TeacherSlotController,
    │   │                  MeetingController, AdminController
    │   ├── service/       AuthService, ParentService, TeacherService, SlotService, SlotGenerator,
    │   │                  MeetingService, AdminService, RolloverService, ClassGroups + Phones (normalisation helpers)
    │   ├── repository/
    │   ├── model/         entities + enums
    │   ├── dto/           <feature>/ *Request, *Response records
    │   ├── mapper/
    │   ├── exception/     ApiException + subclasses, ErrorCode, GlobalExceptionHandler, ErrorResponse
    │   └── scheduler/     MeetingCompletionJob
    ├── main/resources/
    │   ├── application.yml, application-dev.yml, application-prod.yml
    │   └── db/migration/  V001__init.sql, V002__...
    └── test/java/...      mirrors main; see 09
```

The layered-by-type structure of the existing code is kept ([ADR-0002](adr/0002-layered-monolith.md)); the project is small enough.

## 2. Coding rules

### 2.1 General
1. **Java 21 features welcome:** records for DTOs, `switch` expressions, `var` for obvious local types.
2. **Constructor injection** via `@RequiredArgsConstructor`; no field `@Autowired`.
3. **Entities never leave the service layer.** Controllers receive and return DTOs only.
4. Entities use `@Getter @Setter` (+ `@NoArgsConstructor`), **not `@Data`** — `@Data` generates `equals/hashCode/toString` over lazy relations (performance and recursion problems).
5. No `System.out`; use `@Slf4j`. Never log passwords, tokens, phones or children's names.
6. Business numbers come from `AppProperties` (`talk2teach.*`, [03 §5](03-domain-model.md#5-defaults-and-configuration-values)), not literals.
7. Time comes from an injected `Clock`: `LocalDateTime.now(clock)`. This makes time-based rules testable.

### 2.2 Controllers
- Annotate request bodies with `@Valid`. (The current `TimeSlotController` misses it.)
- Get the acting user with `@AuthenticationPrincipal CurrentUser me` — **never** from a path variable.
- Role checks with `@PreAuthorize("hasRole('TEACHER')")` on the class or method; ownership checks in the service.
- Return `ResponseEntity` only when the status is not 200; otherwise return the DTO directly.

### 2.3 Services
- One public method = one use case = one transaction (`@Transactional`, `readOnly = true` for queries).
- Order inside a use case: **load → check ownership → check business rules → change → map**.
- Throw typed exceptions with an `ErrorCode` (§3). Reference the rule in the message: `"BR-18: child already has a meeting with this teacher on 2026-12-14"`.
- "Not found" and "not yours" both throw `NOT_FOUND` — do not reveal that someone else's resource exists.

### 2.4 Repositories
- Prefer derived queries; use `@Query` (JPQL) when a name becomes unreadable.
- Load what the mapper needs in one query (`JOIN FETCH` / `@EntityGraph`) to avoid N+1 on lists (journal, my meetings).
- Never return entities to callers outside services.

### 2.5 DTOs and mappers
- DTOs are `record`s in `dto/<feature>/`, named `<Thing>Request` / `<Thing>Response` as in [05 §4](05-api-contract.md#4-dto-catalog).
- Mappers are plain `@Component` classes (current style). MapStruct may be introduced later; not required.
- Normalisation (trim, lower-case e-mail, phone `+380…`, class group `7-А`) happens in one helper used by all mappers.

## 3. Error handling

```java
public enum ErrorCode {
    VALIDATION_FAILED(400), BUSINESS_RULE_VIOLATION(400), PASSWORD_POLICY(400), OLD_PASSWORD_INCORRECT(400), BAD_REQUEST(400),
    UNAUTHENTICATED(401), INVALID_CREDENTIALS(401), FORBIDDEN(403), PASSWORD_CHANGE_REQUIRED(403),
    NOT_FOUND(404), EMAIL_TAKEN(409), SLOT_NOT_AVAILABLE(409), SLOT_OVERLAP(409), SLOT_BOOKED(409),
    DUPLICATE_MEETING(409), MEETING_LIMIT(409), MEETING_NOT_CANCELLABLE(409), HOMEROOM_TAKEN(409),
    LAST_CHILD(409), LAST_ADMIN(409), ACCOUNT_LOCKED(423), INTERNAL_ERROR(500);
    ...
}

public class ApiException extends RuntimeException {
    private final ErrorCode code;
    private final Map<String, String> errors;   // optional
}
```

- `GlobalExceptionHandler` handles `ApiException`, `MethodArgumentNotValidException`, `ObjectOptimisticLockingFailureException` and `DataIntegrityViolationException` on `ux_meetings_slot_planned` (→ `SLOT_NOT_AVAILABLE`), `AccessDeniedException` (→ `FORBIDDEN`), and a fallback `Exception` (→ `INTERNAL_ERROR`, logged with stack trace, generic message to the client).
- The existing exception classes (`ResourceNotFoundException`, `TimeSlotAlreadyBookedException`, …) become thin subclasses of `ApiException` or are replaced by `new ApiException(ErrorCode.X, msg)`.

## 4. Database & migrations

- **Flyway** owns the schema ([ADR-0011](adr/0011-flyway-migrations.md)); `spring.jpa.hibernate.ddl-auto=validate`.
- Files: `V{NNN}__{snake_case_description}.sql`, never edited after merge — fix with a new migration.
- `V001__init.sql` creates the full schema of [03](03-domain-model.md) including the partial unique index and FKs with the listed `ON DELETE` rules.
- Local data: `db/dev/R__dev_seed.sql` (repeatable, loaded only with profile `dev` via `spring.flyway.locations` in `application-dev.yml`): 1 admin, 5 teachers, 10 parents, slots for the next 2 weeks. All test users have the password `Test1234!`. The script first deletes all data and runs again whenever the file changes.
- Local development database: **`talk2teach_dev`** (default in `application.yml`, `.env.example`, `docker-compose.yml`). Create it once: `CREATE DATABASE talk2teach_dev;`
- The old databases `talk2teach` / `talk2teach_v2` contain only test data and are **not migrated**.

## 5. Implementation notes for tricky parts

### 5.1 Booking (BR-16…BR-21)
```java
@Transactional
public MeetingResponse book(CurrentUser me, MeetingCreateRequest req) {
    ParentProfile parent = parents.findByUserId(me.id()).orElseThrow(notFound());
    Child child = children.findByIdAndParentId(req.childId(), parent.getId()).orElseThrow(notFound()); // BR-17
    TimeSlot slot = slots.findById(req.slotId()).orElseThrow(notFound());
    var now = LocalDateTime.now(clock);
    if (slot.getStatus() != AVAILABLE || !slot.getTeacher().getUser().isActive()
        || slot.getStartAt().isBefore(now.plus(props.booking().minLeadTime())))       // BR-16
        throw new ApiException(SLOT_NOT_AVAILABLE, ...);
    if (meetings.existsPlannedForChildAndTeacherOnDay(child, slot.getTeacher(), slot.getStartAt().toLocalDate()))
        throw new ApiException(DUPLICATE_MEETING, ...);                                // BR-18
    if (meetings.countPlannedFutureByParent(parent, now) >= props.booking().maxPlannedPerParent())
        throw new ApiException(MEETING_LIMIT, ...);                                     // BR-19
    slot.setStatus(BOOKED);                       // @Version on TimeSlot → concurrent booking fails (BR-21)
    Meeting m = Meeting.planned(slot, parent, child, req.message(), now);  // copies child snapshot
    return mapper.toResponse(meetings.saveAndFlush(m));   // flush → unique index checked inside try/handler
}
```

### 5.2 Slot generation (BR-10…BR-14)
`SlotGenerator` is a pure class (no Spring, no DB): input = `SlotBatchRequest`, output = `List<Interval>`. Easy to unit-test exhaustively. `SlotService` then checks overlaps with one query:
`existsByTeacherAndStatusInAndStartAtLessThanAndEndAtGreaterThan(teacher, [AVAILABLE,BOOKED,CLOSED], newEnd, newStart)` per interval (≤ 30), or one query loading the day's slots and checking in memory.

### 5.3 Meeting completion job (BR-24)
- `@EnableScheduling` on a config class; `@Scheduled(cron = "${talk2teach.scheduler.complete-meetings-cron}")`.
- Also run once on `ApplicationReadyEvent` (free hosting sleeps).
- Bulk JPQL update (as in the current `updateStatusForExpiredMeetings`), using `LocalDateTime.now(clock)`.

### 5.4 Admin bootstrap (FR-ADM-10)
On startup (`security/AdminBootstrap`): if no user with role `ADMIN` exists and `T2T_BOOTSTRAP_ADMIN_EMAIL` / `T2T_BOOTSTRAP_ADMIN_PASSWORD` are set, create that admin with `mustChangePassword = true`, full name "Адміністратор" and the e-mail trimmed and lower-cased. Log only "bootstrap admin created".
- No admin and variables not set → log a warning and start normally.
- Password breaks BR-03 → the app does not start (clear error message).

## 6. Gap analysis of the current code

State of `talk2teach/` as of 31.03.2026, compared with this documentation. Each line becomes an issue in Sprint 1–2 ([12](12-roadmap.md)).

| ID | Area | Problem in current code | Fix | Severity |
|---|---|---|---|---|
| GAP-01 | Security | No Spring Security dependency, `security/` package empty, `AuthService`/`AuthController` are comments only | Implement [08](08-security-and-privacy.md) | 🔴 blocker |
| GAP-02 | Security | Passwords stored and compared **in plain text** (`UserService.changePassword`, `AdminService.createUser`) | BCrypt `PasswordEncoder` everywhere | 🔴 blocker |
| GAP-03 | Security | Every endpoint takes `userId` from the path → anyone can act as anyone | `CurrentUser` from token; "me" endpoints ([05 §5](05-api-contract.md#5-mapping-from-current-endpoints)) | 🔴 blocker — ✅ fixed (F-BE-7) |
| GAP-04 | Security | `GET /timeslots`, `GET /meetings/search`, `GET /parent/{id}` expose all data | Remove or restrict to admin | 🔴 — ✅ fixed (F-BE-7) |
| GAP-05 | Bug | `AuthController` maps `/api/auth` while context path is already `/api` → `/api/api/auth` | Map `/auth` | 🟠 — ✅ fixed (F-BE-7) |
| GAP-06 | Bug | Booking does not check that the child belongs to the parent | BR-17 | 🔴 |
| GAP-07 | Bug | Booking: no lead-time / past-slot check, no BR-18/BR-19 | §5.1 | 🟠 |
| GAP-08 | Concurrency | `isBooked` check-then-set without locking → double booking possible | `status` + `@Version` + partial unique index ([ADR-0007](adr/0007-slot-status-and-locking.md)) | 🔴 |
| GAP-09 | Bug | `cancelMeeting` has no ownership check, can cancel `ENDED` meetings, has no reason / cancelled-by | BR-22, BR-23 | 🟠 |
| GAP-10 | Validation | Slot creation: no `@Valid`, no end > start, no future check, no overlap check, classroom not checked | BR-10…BR-14 | 🟠 |
| GAP-11 | Model | `TeacherProfile.classRoom/subjects` are `List<String>` without `@ElementCollection`; JPQL `FROM t.subjects` may fail | `@ElementCollection` tables ([03 §2.4](03-domain-model.md)) | 🟠 |
| GAP-12 | Model | `User` has both `username` and `email` | E-mail is the login ([ADR-0004](adr/0004-email-as-login.md)) | 🟡 |
| GAP-13 | Model | `AdminProfile` has no fields | Remove entity/table — ✅ code removed in Sprint 0 | 🟡 |
| GAP-14 | Model | Table name `childrens` | `children` | 🟡 |
| GAP-15 | Model | `@Data` on entities with lazy relations | `@Getter @Setter` (§2.1) | 🟡 |
| GAP-16 | Model | `Status.ENDED`; no `cancelledBy`, `cancelReason`, snapshots | [03 §2.6](03-domain-model.md) | 🟡 |
| GAP-17 | Bug | `TeacherService.createTeacher` uses `getById` → obscure error for unknown user | Replaced by `POST /admin/teachers` | 🟡 |
| GAP-18 | Admin | `deleteUser` hard-deletes and will fail on FK (profiles, meetings) | Deactivate ([ADR-0010](adr/0010-deactivation-instead-of-delete.md)) | 🟠 |
| GAP-19 | Schema | `ddl-auto=update` | Flyway + `validate` | 🟠 |
| GAP-20 | Config | DB password `1234` committed in `application.properties` | Env variables, `.env` git-ignored — ✅ fixed in Sprint 0 | 🟠 |
| GAP-21 | Time | `LocalDateTime.now()` without clock/zone (scheduler, `@PrePersist`) | Injected `Clock` | 🟡 |
| GAP-22 | Errors | `ErrorResponse` has no `code`; no fallback handler (500 leaks stack trace format) | §3 | 🟡 |
| GAP-23 | Tests | No tests | [09](09-testing.md) | 🟠 |
| GAP-24 | Scheduler | Verify `@EnableScheduling` is present; job does not run after sleep | §5.3 | 🟡 |

What is **good and kept**: layered structure, records for DTOs, separate profiles, mappers, `GlobalExceptionHandler` idea, repository query methods, the scheduler idea, Swagger setup.
