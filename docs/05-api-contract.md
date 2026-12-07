# 05 — API Contract

The REST API between the Angular SPA and the Spring Boot backend. This is the **only** place where endpoints and DTOs are defined. Field rules refer to [03 Domain model](03-domain-model.md) and [02 business rules](02-requirements.md#2-business-rules).

## 1. Conventions

| Topic | Convention |
|---|---|
| Base URL | `/api` (context path). Local: `http://localhost:8080/api` |
| Format | JSON, UTF-8, `camelCase` fields |
| Auth | `Authorization: Bearer <jwt>` on every endpoint except those marked **public** |
| "Me" endpoints | The acting user comes from the token. **No user id in paths for own data** (NFR-SEC-02) |
| IDs | `number` (Long) |
| Date | `"2026-12-14"` (ISO-8601 local date) |
| Date-time | `"2026-12-14T15:00:00"` — school-local, no offset ([ADR-0009](adr/0009-school-local-time.md)) |
| Enums | Upper-case strings as in [03 §4](03-domain-model.md#4-enums) |
| Lists | Plain arrays, except admin user list which is paged: `?page=0&size=20` → `{ content, page, size, totalElements, totalPages }` |
| Create | `201 Created` + body. Actions without body → `204 No Content` |
| Naming | Resources plural (`/teachers`, `/meetings`); actions as sub-resources (`/meetings/{id}/cancel`) |
| Versioning | None in MVP. Breaking changes are avoided; additive changes are allowed |

## 2. Error format

Every non-2xx response has this body (extends the existing `ErrorResponse` record with `code`):

```json
{
  "timestamp": "2026-12-14T15:02:11",
  "status": 409,
  "code": "SLOT_NOT_AVAILABLE",
  "error": "Conflict",
  "message": "Time slot 812 is no longer available",
  "path": "/api/meetings",
  "errors": null
}
```

- `code` is stable and machine-readable; the **frontend maps `code` → Ukrainian text** ([07 §6](07-frontend-guide.md#6-error-messages)). `message` is English, for developers.
- `errors` is a `{ field: message }` map only for `VALIDATION_FAILED`.

| HTTP | `code` | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Bean Validation / format errors (field map in `errors`) |
| 400 | `BUSINESS_RULE_VIOLATION` | A BR is broken; `message` names the rule, e.g. `BR-11: slot more than 60 days ahead` |
| 400 | `PASSWORD_POLICY` | BR-03 |
| 400 | `OLD_PASSWORD_INCORRECT` | Change password with wrong old one |
| 405 / 406 / 415 | `BAD_REQUEST` | Request the API does not support: wrong HTTP method, `Accept` or `Content-Type`. The real HTTP status is kept |
| 401 | `UNAUTHENTICATED` | Missing / invalid / expired token |
| 401 | `INVALID_CREDENTIALS` | Login failed (also for unknown or inactive e-mail) |
| 403 | `FORBIDDEN` | Wrong role or not the owner |
| 403 | `PASSWORD_CHANGE_REQUIRED` | BR-08 |
| 404 | `NOT_FOUND` | Resource does not exist **or is not visible to the caller** |
| 409 | `EMAIL_TAKEN` | BR-01 |
| 409 | `SLOT_NOT_AVAILABLE` | BR-16, BR-21 |
| 409 | `SLOT_OVERLAP` | BR-13; `errors` lists conflicting times |
| 409 | `SLOT_BOOKED` | Delete of a booked slot (BR-15) |
| 409 | `DUPLICATE_MEETING` | BR-18 |
| 409 | `MEETING_LIMIT` | BR-19 |
| 409 | `MEETING_NOT_CANCELLABLE` | Not `PLANNED` or already started |
| 409 | `HOMEROOM_TAKEN` | BR-09 |
| 409 | `LAST_CHILD` | Removing the last child (FR-PROF-02) |
| 409 | `LAST_ADMIN` | BR-26 |
| 423 | `ACCOUNT_LOCKED` | BR-07; `message` contains `lockedUntil` |
| 500 | `INTERNAL_ERROR` | Unexpected; details only in logs |

## 3. Endpoints

Legend — **Who**: `public`, `ANY` (any logged-in role), `P` parent, `T` teacher, `A` admin.

### 3.1 Auth — `/auth`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| POST | `/auth/register-parent` | public | `ParentRegisterRequest` | 201 `AuthResponse` | FR-AUTH-01 |
| POST | `/auth/login` | public | `LoginRequest` | 200 `AuthResponse` | FR-AUTH-02 |
| GET | `/auth/me` | ANY¹ | — | 200 `MeResponse` | FR-AUTH-04 |
| POST | `/auth/change-password` | ANY¹ | `ChangePasswordRequest` | 204 | FR-AUTH-05, 06 |

¹ Allowed even when `mustChangePassword = true`. Logout is client-side (discard token).

### 3.2 Parent cabinet — `/parents/me`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| GET | `/parents/me` | P | — | `ParentProfileResponse` | FR-PROF-01 |
| PATCH | `/parents/me` | P | `ParentUpdateRequest` | `ParentProfileResponse` | FR-PROF-01 |
| POST | `/parents/me/children` | P | `ChildRequest` | 201 `ChildResponse` | FR-PROF-02 |
| PUT | `/parents/me/children/{childId}` | P | `ChildRequest` | `ChildResponse` | FR-PROF-02 |
| DELETE | `/parents/me/children/{childId}` | P | — | 204 | FR-PROF-02 |
| GET | `/parents/me/meetings?scope=upcoming\|past&status=` | P | — | `MeetingResponse[]` | FR-MEET-02 |

### 3.3 Teachers directory — `/teachers`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| GET | `/teachers?name=&subject=` | P, A | — | `TeacherSummaryResponse[]` (active only) | FR-DIR-01 |
| GET | `/teachers/subjects` | P, A | — | `string[]` distinct subjects, sorted | FR-DIR-01 |
| GET | `/teachers/{teacherId}` | P, A | — | `TeacherSummaryResponse` | FR-DIR-02 |
| GET | `/teachers/{teacherId}/available-slots?from=&to=` | P | — | `SlotResponse[]` (AVAILABLE, start ≥ now + 2h) | FR-SLOT-05 |

`teacherId` here is the **teacher profile id** (public identifier), not the user id.

### 3.4 Teacher cabinet — `/teachers/me`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| GET | `/teachers/me` | T | — | `TeacherProfileResponse` | FR-PROF-03 |
| PATCH | `/teachers/me` | T | `TeacherUpdateRequest` | `TeacherProfileResponse` | FR-PROF-03 |
| GET | `/teachers/me/slots?from=&to=` | T | — | `TeacherSlotResponse[]` | FR-SLOT-03 |
| POST | `/teachers/me/slots` | T | `SlotCreateRequest` | 201 `SlotResponse` | FR-SLOT-02 |
| POST | `/teachers/me/slots/batch?dryRun=false` | T | `SlotBatchRequest` | 201 `SlotResponse[]` (200 when `dryRun=true`, nothing saved) | FR-SLOT-01 |
| DELETE | `/teachers/me/slots/{slotId}` | T | — | 204 | FR-SLOT-04 |
| DELETE | `/teachers/me/slots?date=2026-12-14` | T | — | 200 `{ "deleted": 6 }` (only AVAILABLE) | FR-SLOT-04 |
| GET | `/teachers/me/meetings?from=&to=&status=` | T | — | `MeetingResponse[]` sorted by start | FR-MEET-04 |

### 3.5 Meetings — `/meetings`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| POST | `/meetings` | P | `MeetingCreateRequest` | 201 `MeetingResponse` | FR-MEET-01 |
| GET | `/meetings/{id}` | P (own), T (own slot), A | — | `MeetingResponse` | — |
| POST | `/meetings/{id}/cancel` | P (own), T (own slot), A | `CancelMeetingRequest` | 200 `MeetingResponse` | FR-MEET-03, 05 |

The service decides `cancelledBy` from the caller's role; `reason` is required for `T` and `A`.

### 3.6 Admin — `/admin`

| Method | Path | Who | Request | Response | Req. |
|---|---|---|---|---|---|
| GET | `/admin/users?role=&q=&active=&page=&size=` | A | — | `Page<UserAdminResponse>` | FR-ADM-03 |
| GET | `/admin/users/{userId}` | A | — | `UserAdminResponse` | FR-ADM-03 |
| POST | `/admin/teachers` | A | `TeacherCreateRequest` | 201 `StaffCreatedResponse` | FR-ADM-01 |
| POST | `/admin/admins` | A | `AdminCreateRequest` | 201 `StaffCreatedResponse` | FR-ADM-02 |
| POST | `/admin/users/{userId}/reset-password` | A | — | 200 `TemporaryPasswordResponse` | FR-ADM-04 |
| POST | `/admin/users/{userId}/deactivate` | A | — | 200 `DeactivationResponse` | FR-ADM-05 |
| POST | `/admin/users/{userId}/reactivate` | A | — | 204 | FR-ADM-05 |
| PATCH | `/admin/users/{userId}/email` | A | `{ "email": "..." }` | `UserAdminResponse` | FR-ADM-06 (S) |
| PATCH | `/admin/teachers/{userId}` | A | `TeacherUpdateRequest` | `TeacherProfileResponse` | FR-ADM-01 |
| DELETE | `/admin/parents/{userId}` | A | — | 204 | FR-ADM-09 (S) |
| GET | `/admin/meetings?date=` | A | — | `MeetingResponse[]` | FR-ADM-07 (S) |
| GET | `/admin/rollover/preview` | A | — | `RolloverPreviewResponse` | FR-ADM-08 (S) |
| POST | `/admin/rollover` | A | `{ "academicYear": "2027/2028" }` | 200 `RolloverPreviewResponse` (result) | FR-ADM-08 (S) |

### 3.7 Technical

| Method | Path | Who | Purpose |
|---|---|---|---|
| GET | `/actuator/health` | public | Health check for hosting and uptime monitor |
| GET | `/swagger-ui.html`, `/v3/api-docs` | dev profile only | API documentation |

## 4. DTO catalog

Validation annotations are shown in brackets. All strings are trimmed by the backend.

### 4.1 Auth

```jsonc
// ParentRegisterRequest
{
  "email": "olena.koval@gmail.com",       // [@NotBlank @Email @Size(max=254)] BR-01
  "password": "Spring2026",               // [@NotBlank] BR-03
  "fullName": "Олена Коваль",             // [@NotBlank @Size(2,100)]
  "phone": "+380671234567",               // [@NotBlank] BR-02, normalised
  "privacyAccepted": true,                // [@AssertTrue]
  "children": [                           // [@NotEmpty @Size(max=10) @Valid]
    { "fullName": "Іван Коваль", "classGroup": "7-А" }
  ]
}

// LoginRequest
{ "email": "olena.koval@gmail.com", "password": "Spring2026" }

// AuthResponse
{
  "token": "eyJhbGciOi...",
  "expiresAt": "2026-12-14T23:00:00",
  "user": { /* MeResponse */ }
}

// MeResponse
{
  "id": 17, "email": "olena.koval@gmail.com", "fullName": "Олена Коваль",
  "role": "PARENT", "mustChangePassword": false
}

// ChangePasswordRequest
{ "oldPassword": "...", "newPassword": "...", "confirmPassword": "..." }
```

### 4.2 Profiles & directory

```jsonc
// ChildRequest
{ "fullName": "Іван Коваль", "classGroup": "7-А" }   // BR-04, BR-05
// ChildResponse
{ "id": 5, "fullName": "Іван Коваль", "classGroup": "7-А" }

// ParentProfileResponse
{ "userId": 17, "email": "...", "fullName": "...", "phone": "+380...", "children": [ /* ChildResponse */ ] }
// ParentUpdateRequest — all optional, children are edited via /children endpoints
{ "fullName": "...", "phone": "+380..." }

// TeacherProfileResponse (own cabinet / admin)
{
  "userId": 3, "teacherId": 1, "email": "...", "fullName": "Марія Петренко", "phone": null,
  "subjects": ["Математика", "Алгебра"], "classrooms": ["214"], "homeroomClass": "7-А"
}
// TeacherUpdateRequest — all optional (null = unchanged); lists replace the whole collection; "" clears phone / homeroomClass
{ "fullName": "...", "phone": "...", "subjects": ["..."], "classrooms": ["..."], "homeroomClass": "7-А" }

// TeacherSummaryResponse (what parents see — no e-mail, no phone)
{
  "teacherId": 1, "fullName": "Марія Петренко",
  "subjects": ["Математика"], "classrooms": ["214"], "homeroomClass": "7-А",
  "freeSlotsNext14Days": 12
}
```

### 4.3 Slots

```jsonc
// SlotCreateRequest
{ "startAt": "2026-12-14T15:00:00", "endAt": "2026-12-14T15:15:00", "classroom": "214" }

// SlotBatchRequest
{
  "date": "2026-12-14",          // BR-11
  "from": "15:00", "to": "17:00", // BR-12
  "slotMinutes": 15,             // BR-10
  "breakMinutes": 0,             // BR-10
  "classroom": "214"             // BR-14
}

// SlotResponse
{ "id": 812, "startAt": "2026-12-14T15:00:00", "endAt": "2026-12-14T15:15:00", "classroom": "214", "status": "AVAILABLE" }

// TeacherSlotResponse = SlotResponse + booked meeting summary
{ /* SlotResponse */, "meeting": { "id": 301, "status": "PLANNED", "childName": "Іван Коваль", "classGroup": "7-А", "parentName": "Олена Коваль" } }
```

### 4.4 Meetings

```jsonc
// MeetingCreateRequest
{ "slotId": 812, "childId": 5, "message": "Хочу обговорити контрольну" }   // BR-20

// CancelMeetingRequest
{ "reason": "Захворіла, перенесемо на четвер" }   // required for teacher/admin, 5–300

// MeetingResponse
{
  "id": 301,
  "status": "PLANNED",
  "startAt": "2026-12-14T15:00:00",
  "endAt": "2026-12-14T15:15:00",
  "classroom": "214",
  "teacher": { "teacherId": 1, "fullName": "Марія Петренко", "subjects": ["Математика"] },
  "parent":  { "fullName": "Олена Коваль", "phone": "+380671234567", "email": "..." }, // visible to the teacher of this meeting and admins; null for "deleted user"
  "child":   { "fullName": "Іван Коваль", "classGroup": "7-А" },                     // from snapshot
  "message": "Хочу обговорити контрольну",
  "cancelledBy": null, "cancelReason": null, "cancelledAt": null,
  "createdAt": "2026-12-10T19:41:03"
}
```

### 4.5 Admin

```jsonc
// TeacherCreateRequest
{ "email": "...", "fullName": "...", "phone": null, "subjects": ["..."], "classrooms": ["..."], "homeroomClass": null }
// AdminCreateRequest
{ "email": "...", "fullName": "..." }

// StaffCreatedResponse / TemporaryPasswordResponse — password is shown ONCE and never stored in clear text
{ "userId": 23, "email": "...", "temporaryPassword": "k7Pq2xWm9a" }

// UserAdminResponse
{
  "id": 23, "email": "...", "fullName": "...", "phone": "...", "role": "TEACHER",
  "active": true, "mustChangePassword": true, "lockedUntil": null,
  "lastLoginAt": null, "createdAt": "..."
}

// DeactivationResponse
{ "userId": 23, "cancelledMeetings": 3, "closedSlots": 10 }

// RolloverPreviewResponse
{ "academicYear": "2027/2028", "childrenPromoted": 812, "childrenGraduated": 74, "homeroomChanges": [ { "teacher": "...", "from": "7-А", "to": "8-А" } ] }
```

## 5. Mapping from current endpoints

| Current (03.2026 code) | New |
|---|---|
| `POST /admin/create` + `POST /teacher/create/{userId}` | `POST /admin/teachers` (one call) |
| `POST /parent/create/{userId}` | `POST /auth/register-parent` |
| `GET /parent/profile/{userId}`, `PATCH /parent/{userId}/update` | `GET/PATCH /parents/me` |
| `GET /parent/{userId}/myMeetings` | `GET /parents/me/meetings` |
| `GET /teacher`, `GET /teacher/{teacherId}` | `GET /teachers`, `GET /teachers/{teacherId}` |
| `GET /teacher/profile/{userId}`, `PATCH /teacher/{userId}/update` | `GET/PATCH /teachers/me` |
| `GET /teacher/{userId}/timeslots` | `GET /teachers/me/slots` |
| `GET /teacher/{userId}/meetings` | `GET /teachers/me/meetings` |
| `POST /timeslots/teacher/{userId}` | `POST /teachers/me/slots` (+ `/batch`) |
| `GET /timeslots`, `GET /timeslots/{id}` | removed (no use case; leaks data) |
| `GET /timeslots/{userId}/available-slots` | `GET /teachers/{teacherId}/available-slots` |
| `DELETE /timeslots/{id}` | `DELETE /teachers/me/slots/{slotId}` |
| `POST /meetings/{userId}` | `POST /meetings` |
| `GET /meetings/search` | `GET /admin/meetings` |
| `PATCH /meetings/{id}/cancel` | `POST /meetings/{id}/cancel` |
| `PUT /user/changePassword/{userId}` | `POST /auth/change-password` |
| `GET /admin/users`, `DELETE /admin/users/{id}` | `GET /admin/users` (paged), deactivate instead of delete |
