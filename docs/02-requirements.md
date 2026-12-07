# 02 — Requirements

This document defines **what** the system must do. **How** data looks is in [03 Domain model](03-domain-model.md); **how** it is exposed is in [05 API contract](05-api-contract.md).

Priority (MoSCoW): **M** = must (MVP), **S** = should (MVP if time allows), **C** = could (extension package).

---

## 1. Functional requirements

### 1.1 Authentication & account — `FR-AUTH`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-AUTH-01 | A guest can register as a **parent** with full name, e-mail, phone, password and at least one child (full name + class group), after accepting the privacy notice. | M | BR-01…BR-05 |
| FR-AUTH-02 | A user can log in with e-mail and password and receives an access token (JWT). | M | BR-06, BR-07 |
| FR-AUTH-03 | A user can log out (client discards the token). | M | — |
| FR-AUTH-04 | A logged-in user can get information about themself: id, e-mail, role, full name, `mustChangePassword`. | M | — |
| FR-AUTH-05 | A user can change their password by giving the old one. | M | BR-03 |
| FR-AUTH-06 | A user whose password was set by an admin must change it at the next login before using anything else. | M | BR-08 |
| FR-AUTH-07 | After 5 failed login attempts in a row the account is locked for 15 minutes. | S | BR-07 |
| FR-AUTH-08 | A user can reset a forgotten password via an e-mail link. | C (PKG-02) | — |

### 1.2 Profiles — `FR-PROF`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-PROF-01 | A parent can view and edit their full name and phone. | M | BR-02 |
| FR-PROF-02 | A parent can add, edit and remove children. A parent always has at least one child. | M | BR-04, BR-05, BR-19 |
| FR-PROF-03 | A teacher can view and edit their full name, phone, subjects, classrooms and homeroom class. | M | BR-09 |
| FR-PROF-04 | Changing the e-mail (login) is done by an admin only. | M | — |

### 1.3 Teachers directory — `FR-DIR`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-DIR-01 | A parent can list active teachers, filtered by part of the name and/or subject. | M | — |
| FR-DIR-02 | A parent can view a teacher card: name, subjects, classrooms, homeroom class, number of free slots in the next 14 days. | M | — |
| FR-DIR-03 | Teachers whose homeroom class matches one of the parent's children are shown first. | S | — |

### 1.4 Time slots — `FR-SLOT`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-SLOT-01 | A teacher can generate slots for one date from a time range, a slot length and an optional break between slots, in one classroom. | M | BR-10…BR-14 |
| FR-SLOT-02 | A teacher can create one single slot (same rules, one slot). | M | BR-10…BR-14 |
| FR-SLOT-03 | A teacher can list their own slots for a date range with their status and, if booked, the meeting. | M | — |
| FR-SLOT-04 | A teacher can delete an `AVAILABLE` slot, or all `AVAILABLE` slots of one day at once. | M | BR-15 |
| FR-SLOT-05 | A parent can list the `AVAILABLE` future slots of one teacher for a date range. | M | BR-16 |
| FR-SLOT-06 | A teacher can define a weekly recurring schedule. | C (PKG-05) | — |

### 1.5 Meetings — `FR-MEET`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-MEET-01 | A parent can book an available slot for one of their children with an optional message. | M | BR-16…BR-21 |
| FR-MEET-02 | A parent can list their meetings (upcoming first, then past), filtered by status. | M | — |
| FR-MEET-03 | A parent can cancel their own `PLANNED` meeting before it starts. The slot becomes available again. | M | BR-22 |
| FR-MEET-04 | A teacher can see their journal: meetings for a day or a date range with time, classroom, parent name, parent phone, pupil name, class group, message and status. | M | — |
| FR-MEET-05 | A teacher can cancel a `PLANNED` meeting with a mandatory reason. The parent sees the reason. The slot is closed, not re-opened. | M | BR-23 |
| FR-MEET-06 | `PLANNED` meetings whose end time has passed become `COMPLETED` automatically. | M | BR-24 |
| FR-MEET-07 | Parent and teacher receive e-mails about booking, cancellation and a reminder one day before. | C (PKG-01, PKG-06) | — |
| FR-MEET-08 | A meeting can be online, with a video-call link instead of a classroom. | C (PKG-03) | — |

### 1.6 Administration — `FR-ADM`

| ID | Requirement | Priority | Rules |
|---|---|---|---|
| FR-ADM-01 | An admin can create a teacher account (e-mail, full name, phone, subjects, classrooms, homeroom class) with a generated temporary password shown once. | M | BR-08, BR-09 |
| FR-ADM-02 | An admin can create another admin account. | M | BR-08 |
| FR-ADM-03 | An admin can list and search users by role, name, e-mail and active state. | M | — |
| FR-ADM-04 | An admin can reset any user's password to a new temporary one. The reset also lifts a login lock (BR-07). Not for the admin's own account (they use change password). | M | BR-08 |
| FR-ADM-05 | An admin can deactivate and reactivate a user. A deactivated user cannot log in; their future meetings are cancelled. | M | BR-25, BR-26 |
| FR-ADM-06 | An admin can change a user's e-mail. | S | BR-01 |
| FR-ADM-07 | An admin can view all meetings for a date (school-wide overview). | S | — |
| FR-ADM-08 | An admin can run the academic year rollover. | S | BR-27 |
| FR-ADM-09 | An admin can permanently delete a parent and all their data on request (right to erasure). | S | BR-28 |
| FR-ADM-10 | The first admin account is created automatically from environment variables on first start. | M | — |

---

## 2. Business rules

### Accounts
| ID | Rule |
|---|---|
| BR-01 | E-mail is the login. It is unique (case-insensitive), stored lower-case, max 254 chars, valid format. |
| BR-02 | Full name: 2–100 chars. Phone: Ukrainian format, normalised to `+380XXXXXXXXX`. Phone is **required** for parents (the teacher must be able to call) and optional for teachers. |
| BR-03 | Password: 8–64 chars, at least one letter and one digit. Stored only as a BCrypt hash. The new password must differ from the old one. |
| BR-04 | A parent has 1–10 children. Child full name: 2–100 chars. |
| BR-05 | Class group format: grade `1`–`12`, hyphen, one capital Ukrainian letter — regex `^(1[0-2]\|[1-9])-[А-ЯҐЄІЇ]$`, e.g. `7-А`, `11-Б`. Input is normalised (trim, upper-case, Latin look-alikes `A/B/C…` mapped to Cyrillic). |
| BR-06 | Only active users can log in. The token lifetime is 8 hours ([ADR-0006](adr/0006-stateless-jwt.md)). |
| BR-07 | 5 consecutive failed logins → login blocked for 15 minutes for that e-mail. The response does not reveal whether the e-mail exists. |
| BR-08 | Accounts created or reset by an admin get a random 10-char temporary password and `mustChangePassword = true`. While it is true, every endpoint except `GET /auth/me` and `POST /auth/change-password` returns `403 PASSWORD_CHANGE_REQUIRED`. |
| BR-09 | Teacher: 1–10 subjects, 1–5 classrooms (each 1–20 chars), homeroom class optional and in BR-05 format. A class group can have at most one active homeroom teacher. |

### Time slots
| ID | Rule |
|---|---|
| BR-10 | Slot length: 5–60 minutes. Break between generated slots: 0–30 minutes. |
| BR-11 | Slots can only be created in the future and at most **60 days** ahead. Times are school-local ([ADR-0009](adr/0009-school-local-time.md)). |
| BR-12 | One generation request covers one date, time range between 07:00 and 21:00, and creates at most 30 slots. Slots that would not fit fully into the range are not created. |
| BR-13 | A teacher's slots must not overlap with any of their own non-deleted slots (`AVAILABLE`, `BOOKED`, `CLOSED`). On overlap the whole request is rejected and the conflicting times are listed. |
| BR-14 | The classroom of a slot must be one of the teacher's classrooms. |
| BR-15 | Only `AVAILABLE` slots can be deleted. A `BOOKED` slot is freed only by cancelling its meeting. |

### Booking & meetings
| ID | Rule |
|---|---|
| BR-16 | A slot can be booked only if it is `AVAILABLE`, its teacher is active, and it starts at least **2 hours** from now. |
| BR-17 | The child must belong to the booking parent. |
| BR-18 | One child can have at most one `PLANNED` meeting with the same teacher on the same day. |
| BR-19 | A parent can have at most 10 `PLANNED` future meetings in total (anti-abuse). |
| BR-20 | Message: optional, max 500 chars, plain text. |
| BR-21 | Two parents booking the same slot at the same moment: exactly one succeeds, the other gets `409 SLOT_NOT_AVAILABLE` ([ADR-0007](adr/0007-slot-status-and-locking.md)). |
| BR-22 | Parent cancellation: only own `PLANNED` meetings, only before the start. The slot returns to `AVAILABLE` if it still starts in the future; otherwise it becomes `CLOSED`. |
| BR-23 | Teacher cancellation: only meetings on own slots, only `PLANNED`, reason 5–300 chars required. The slot becomes `CLOSED` (the teacher is unavailable at that time). |
| BR-24 | Every 15 minutes `PLANNED` meetings with `slot.end < now` become `COMPLETED`. Completed and cancelled meetings are never changed again. |
| BR-25 | Deactivating a teacher cancels their future `PLANNED` meetings with reason "Teacher is unavailable" and closes their future slots. |
| BR-26 | Deactivating a parent cancels their future `PLANNED` meetings (slots return to `AVAILABLE`). An admin cannot deactivate themself or the last active admin. |
| BR-27 | Rollover: every child's grade +1; children whose new grade would exceed the configured last grade (default 11) are removed; homeroom classes of teachers are shifted the same way; the operation is logged and can run once per academic year (confirmed by typing the year). |
| BR-28 | Permanent deletion of a parent removes their children and anonymises their past meetings (`parent = null`, `child = null`, kept for teacher's history as "deleted user"). |

---

## 3. Non-functional requirements

| ID | Category | Requirement | Priority |
|---|---|---|---|
| NFR-SEC-01 | Security | All endpoints except register, login and health require a valid JWT. | M |
| NFR-SEC-02 | Security | Users only see and change their own data; identity comes from the token, never from a path or body id. | M |
| NFR-SEC-03 | Security | Passwords hashed with BCrypt (cost 10+). No secrets in the repository. | M |
| NFR-SEC-04 | Security | HTTPS only in production; CORS allows only the frontend origin. | M |
| NFR-PRIV-01 | Privacy | Only data needed for consultations is collected (see [08](08-security-and-privacy.md) §5). | M |
| NFR-PRIV-02 | Privacy | Parent phone and e-mail are visible only to teachers the parent booked and to admins. | M |
| NFR-PERF-01 | Performance | Typical API response < 500 ms when warm. A cold start of up to 60 s on free hosting is accepted. | M |
| NFR-PERF-02 | Capacity | Designed for 1 school: ≤ 100 teachers, ≤ 2 000 parents, ≤ 200 concurrent users at peak. | M |
| NFR-USE-01 | Usability | UI in Ukrainian, works on a 360 px wide phone, booking in ≤ 3 screens. | M |
| NFR-USE-02 | Usability | Every error message shown to a user is in Ukrainian and says what to do. | M |
| NFR-REL-01 | Reliability | Daily automated database backup, kept 30 days; restore tested once before go-live. | M |
| NFR-MAINT-01 | Maintainability | Schema changes only via Flyway migrations. | M |
| NFR-MAINT-02 | Maintainability | Business rules covered by automated tests; CI must be green to merge. | M |
| NFR-MAINT-03 | Maintainability | Routine school tasks need no developer (runbook in [10](10-devops.md)). | M |
| NFR-COST-01 | Cost | Running cost 0 per month. | M |
| NFR-OBS-01 | Observability | Structured logs with request id; no personal data or tokens in logs. | S |

---

## 4. User stories

Acceptance criteria are written so they can be turned 1:1 into test cases in [09](09-testing.md).

### US-01 — Parent registration (FR-AUTH-01) — M
*As a parent, I want to create an account with my children, so that I can book consultations.*
- Given valid data and accepted privacy notice → account created, I am logged in and see the teachers list.
- Given an e-mail already in use → error "Цей e-mail вже зареєстровано".
- Given a class like `7a` → it is saved as `7-А`; `13-А` is rejected.
- Without accepting the privacy notice the button is disabled and the API returns 400.

### US-02 — Login (FR-AUTH-02, FR-AUTH-07) — M
*As any user, I want to log in with my e-mail and password.*
- Correct credentials → token; I land on the home page of my role.
- Wrong password → generic error, no hint whether the e-mail exists.
- 5 wrong attempts → next attempt blocked for 15 minutes (S).
- Deactivated user → generic error.

### US-03 — Forced password change (FR-AUTH-06) — M
*As a teacher created by the admin, I must set my own password at first login.*
- After login with the temporary password I see only the "change password" screen.
- After changing it I reach my journal; the temporary password no longer works.

### US-04 — Teacher generates slots (FR-SLOT-01) — M
*As a teacher, I want to open Monday 15:00–17:00 in 15-minute slots in room 214 in one step.*
- Preview shows 8 slots before saving.
- Saving creates 8 `AVAILABLE` slots.
- If 15:30–15:45 already exists → nothing is created, the conflict is shown.
- A date in the past or more than 60 days ahead is rejected.

### US-05 — Parent finds a teacher (FR-DIR-01, FR-DIR-02) — M
*As a parent, I want to find my child's maths teacher.*
- Typing part of the name or choosing a subject filters the list.
- The card shows subjects, classrooms, homeroom class and how many free slots there are.

### US-06 — Parent books a slot (FR-MEET-01) — M
*As a parent, I want to choose a free time and tell the teacher why I am coming.*
- I see free slots grouped by day; I choose a slot, a child (pre-selected if only one) and write a message.
- After confirming, the meeting appears in "My meetings" as *Заплановано*; the slot disappears for other parents.
- If someone booked it a second earlier → message "Цей час щойно зайняли, оберіть інший" and the list refreshes.
- Booking a slot starting in less than 2 hours, or a second meeting with the same teacher on the same day for the same child, is rejected with a clear message.

### US-07 — Parent cancels (FR-MEET-03) — M
- I can cancel an upcoming meeting after confirming; it shows *Скасовано вами*; the slot is free again.
- Past or already cancelled meetings have no cancel button and the API returns 409.

### US-08 — Teacher journal (FR-MEET-04) — M
*As a teacher, I want to see today's consultations with all contact data.*
- The journal opens on today; I can switch day or choose "this week".
- Each row: time, room, parent, phone (tap to call), pupil, class, message, status.

### US-09 — Teacher cancels (FR-MEET-05) — M
- Cancelling requires a reason of at least 5 characters.
- The parent sees *Скасовано вчителем* with the reason; the slot is closed.

### US-10 — Admin creates a teacher (FR-ADM-01) — M
- After saving, the temporary password is shown once with a "copy" button and a hint to give it to the teacher in person.
- The teacher appears in the parents' directory.

### US-11 — Admin resets a password (FR-ADM-04) — M
- New temporary password shown once; the user must change it at next login.

### US-12 — Admin deactivates a user (FR-ADM-05) — M
- Confirmation dialog shows how many future meetings will be cancelled.
- The user can no longer log in; reactivation restores login but not cancelled meetings.

### US-13 — Profile (FR-PROF-01…03, FR-AUTH-05) — M
- I can edit my data and children (parent) or subjects/classrooms (teacher), and change my password.
- A parent cannot remove their last child.

### US-14 — Academic year rollover (FR-ADM-08) — S
- The admin sees a preview: how many children move up, how many graduate, which homeroom classes change.
- The admin confirms by typing the new academic year (e.g. `2027/2028`).

### US-15 — Automatic completion (FR-MEET-06) — M
- 15 minutes after a meeting's end at the latest, it shows *Відбулася* for both sides.
