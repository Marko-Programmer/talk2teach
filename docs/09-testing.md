# 09 — Testing

## 1. Strategy

Tests protect the **business rules** and the **security rules** — the parts where a bug harms real people (double bookings, leaked phone numbers). Pixel-perfect UI and trivial getters are not tested.

| Level | Tool | What | Target |
|---|---|---|---|
| Unit | JUnit 5, Mockito, AssertJ | Services with mocked repositories and a fixed `Clock`; `SlotGenerator`; normalisation helpers | Every BR-xx has at least one test |
| Repository | `@DataJpaTest` + **Testcontainers PostgreSQL** | Custom queries, partial unique index, Flyway migrations apply | Every `@Query` |
| Web / security | `@WebMvcTest` or `@SpringBootTest` + MockMvc, `spring-security-test` | Status codes, validation, JSON shape, **authorization matrix** | Every endpoint × every role |
| Integration | `@SpringBootTest` + Testcontainers | Full booking flow incl. concurrency test | Critical paths |
| Frontend unit | Vitest | Guards, interceptors, `AuthStore`, validators, error mapping | Core folder |
| Manual E2E | Checklist (§4) | Whole app in the browser on desktop and phone | Before each release |
| Acceptance (UAT) | Real users at school (§5) | Usability and fit | Before v1.0 |

Coverage is not a goal by itself; as orientation, `service` package ≥ 80 % line coverage (JaCoCo report in CI).

## 2. Conventions

- Test class per production class: `MeetingServiceTest`, `MeetingControllerTest`.
- Method names: `book_whenSlotStartsInLessThan2Hours_throwsSlotNotAvailable()`.
- Given / When / Then comments for anything longer than 5 lines.
- Time: `Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneId.of("Europe/Kyiv"))`.
- Test data via small builders in `support/` (`TestUsers.parent()`, more builders are added with the stories that need them), not copy-pasted constructors.
- Integration tests extend `support/IntegrationTest`: whole app, MockMvc, profile `test` (no dev seed), one PostgreSQL 18 container for all classes (`TestcontainersConfig`). **Docker must be running** for `./mvnw verify`, locally and in CI. Tests that change data are `@Transactional` (rolled back).
- The authorization matrix lives in `AuthorizationMatrixTest`; every story that adds or rewrites an endpoint adds its rows there.
- A test case ID (`TC-nn`) appears in the `@DisplayName` when it implements one from §3.

## 3. Test cases

### 3.1 Authentication & accounts
| ID | Case | Expected | Rule |
|---|---|---|---|
| TC-01 | Register parent with valid data | 201, token, parent + children saved, password hashed | FR-AUTH-01 |
| TC-02 | Register with existing e-mail (different case) | 409 `EMAIL_TAKEN` | BR-01 |
| TC-03 | Register with class `7a`, `7-a`, `13-А` | `7-А`, `7-А`, 400 | BR-05 |
| TC-04 | Register with weak password `12345678` | 400 `PASSWORD_POLICY` | BR-03 |
| TC-05 | Register without privacy consent | 400 | FR-AUTH-01 |
| TC-06 | Login correct / wrong password / unknown e-mail / inactive user | 200 / 401 / 401 / 401, same body for all 401 | BR-06 |
| TC-07 | 5 wrong logins, then correct one | 423 until 15 min passed (move clock) | BR-07 |
| TC-08 | User with `mustChangePassword` calls `/parents/me` | 403 `PASSWORD_CHANGE_REQUIRED`; `/auth/me` works | BR-08 |
| TC-09 | Change password with wrong old / same as old / valid | 400 / 400 / 204, old one no longer works | FR-AUTH-05 |

### 3.2 Slots
| ID | Case | Expected | Rule |
|---|---|---|---|
| TC-10 | Batch 15:00–17:00, 15 min, no break | 8 slots, 15:00…16:45 | FR-SLOT-01 |
| TC-11 | Batch 15:00–16:00, 20 min, 5 min break | 15:00, 15:25 (15:50 doesn't fit) → 2 slots | BR-12 |
| TC-12 | Batch with `dryRun=true` | Same list, nothing saved | FR-SLOT-01 |
| TC-13 | Batch overlapping one existing slot | 409 `SLOT_OVERLAP`, nothing saved, conflicts listed | BR-13 |
| TC-14 | Slot in the past / 61 days ahead / length 4 or 61 min / classroom not own | 400 each | BR-10, 11, 14 |
| TC-15 | Batch producing 31 slots | 400 | BR-12 |
| TC-16 | Delete AVAILABLE / BOOKED slot | 204 / 409 `SLOT_BOOKED` | BR-15 |
| TC-17 | Teacher deletes another teacher's slot | 404 | NFR-SEC-02 |

### 3.3 Booking & meetings
| ID | Case | Expected | Rule |
|---|---|---|---|
| TC-20 | Book available slot for own child | 201, meeting PLANNED, slot BOOKED, snapshot filled | FR-MEET-01 |
| TC-21 | Book for another parent's child | 404 | BR-17 |
| TC-22 | Book slot starting in 1 h 59 min | 409 `SLOT_NOT_AVAILABLE` | BR-16 |
| TC-23 | Book BOOKED / CLOSED slot | 409 | BR-16 |
| TC-24 | Same child, same teacher, same day, second slot | 409 `DUPLICATE_MEETING` | BR-18 |
| TC-25 | 11th planned meeting | 409 `MEETING_LIMIT` | BR-19 |
| TC-26 | **Two threads book the same slot simultaneously** | Exactly one 201, one 409; one meeting in DB | BR-21 |
| TC-27 | Parent cancels own future meeting | CANCELLED by PARENT, slot AVAILABLE | BR-22 |
| TC-28 | Parent cancels meeting of another parent | 404 | BR-22 |
| TC-29 | Cancel COMPLETED / CANCELLED / started meeting | 409 `MEETING_NOT_CANCELLABLE` | BR-22 |
| TC-30 | Teacher cancels without reason / with reason | 400 / CANCELLED by TEACHER, slot CLOSED, reason visible to parent | BR-23 |
| TC-31 | Scheduler with clock after slot end | PLANNED → COMPLETED; CANCELLED untouched | BR-24 |
| TC-32 | Slot freed by parent cancel can be booked by another parent | 201 (partial unique index allows it) | BR-22 |

### 3.4 Admin
| ID | Case | Expected | Rule |
|---|---|---|---|
| TC-40 | Create teacher | 201 with temporary password; login forces change | FR-ADM-01, BR-08 |
| TC-41 | Create teacher with homeroom class already taken | 409 `HOMEROOM_TAKEN` | BR-09 |
| TC-42 | Reset password | Old password fails, temp works, `mustChangePassword` | FR-ADM-04 |
| TC-43 | Deactivate teacher with 3 future meetings | Meetings CANCELLED by ADMIN with reason, slots CLOSED, login fails | BR-25 |
| TC-44 | Deactivate self / last admin | 409 `LAST_ADMIN` | BR-26 |
| TC-45 | Rollover preview and run | Grades +1, 11th removed, homeroom shifted, second run in same year rejected | BR-27 |
| TC-46 | Delete parent with past meetings | Parent and children gone, meetings kept with snapshot and `parent = null` | BR-28 |

### 3.5 Security (authorization matrix)
| ID | Case | Expected |
|---|---|---|
| TC-SEC-01 | Every non-public endpoint without token | 401 |
| TC-SEC-02 | Every endpoint called with each wrong role (parameterised test over [08 §3](08-security-and-privacy.md#3-authorization-matrix)) | 403 |
| TC-SEC-03 | Expired / tampered token | 401 |
| TC-SEC-04 | `TeacherSummaryResponse` JSON never contains `email` or `phone` | — |
| TC-SEC-05 | `MeetingResponse.parent.phone` is present for the meeting's teacher, absent elsewhere | — |
| TC-SEC-06 | No response anywhere contains `password` / `passwordHash` | — |

## 4. Manual release checklist

Run on the deployed environment, on a desktop browser **and** a phone.

1. Register a parent with 2 children → land on teacher list.
2. Admin creates a teacher → teacher logs in, changes password.
3. Teacher generates tomorrow 15:00–16:00 × 15 min, preview then save.
4. Parent books 15:15 for child 1 with a message → appears in "My meetings".
5. Second browser (other parent) sees 15:15 gone.
6. Teacher journal shows the meeting with phone link.
7. Teacher cancels with reason → parent sees reason; slot not bookable.
8. Parent books 15:30, cancels → slot bookable again.
9. Admin deactivates the teacher → teacher can't log in; teacher hidden from directory.
10. Logout / login / token expiry (set TTL to 2 min in a test env).
11. Cold start: first request after 20 min idle shows the "server is waking up" hint.

## 5. User acceptance test with the school

- **Participants:** Marko's mother (teacher), 2 more teachers, 3–5 parents, 1 admin (deputy principal or secretary).
- **Tasks:** the US-01…US-13 scenarios, given as plain tasks ("Запишіться до вчителя математики на найближчий вільний час").
- **Observe, don't help.** Record where people hesitate.
- **Pass criteria:** every participant completes their tasks without help; no blocker bugs; admin completes US-10 and US-11 with the runbook only.
- Findings become issues labelled `uat`.

## 6. Definition of Done (for a story)

- [ ] Acceptance criteria of the user story met
- [ ] Unit tests for new business rules; authorization tests for new endpoints
- [ ] CI green (build, tests, lint)
- [ ] Docs updated (02/03/05 if rules, model or API changed)
- [ ] Reviewed by Marko (read, run locally, understood)
- [ ] Ukrainian UI texts checked; works at 360 px
