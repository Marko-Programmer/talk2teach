# 12 — Roadmap & Sprint Plan

The plan finishes the **MVP first** and adds extension packages later. Capacity is uncertain (5–15 h/week of Marko's time, most code written by the AI), so the plan has scenarios and a cut list.

## 1. Starting point (05.12.2026)

| Part | State | Remaining work |
|---|---|---|
| Domain & business logic | ~60 % — entities, services, booking, scheduler exist | Rule fixes GAP-06…GAP-18, new slot model, batch generation |
| Security | 0 % | Everything in [08](08-security-and-privacy.md) |
| Frontend | 0 % in new project; ~70 % of screens exist in OLD | Port + adapt ([07 §7](07-frontend-guide.md#7-reusing-the-old-prototype-talk2teach-old)) |
| Tests | 0 % | [09](09-testing.md) |
| DevOps | Git repo only | CI, Docker, hosting, backups |
| Docs | ✅ v0.1 | Keep up to date |

## 2. Timeline

| Phase | Dates | Output |
|---|---|---|
| Documentation & decisions | 05.12 – 06.12.2026 | This documentation v0.1 ✅ |
| **Sprint 0** — Cleanup | 06.12.2026 | Repo cleaned, folders renamed, secrets out of Git ✅ |
| **Sprint 1** — Foundation & security | 07.12 – 20.12 | `v0.1.0` |
| **Sprint 2** — Scheduling core (holidays, 3 weeks, reduced capacity) | 21.12 – 10.01.2027 | `v0.2.0` |
| **Sprint 3** — Frontend: auth & parent + first deploy | 11.01 – 24.01 | `v0.3.0` on demo URL |
| **Sprint 4** — Frontend: teacher & admin | 25.01 – 07.02 | `v0.4.0` = **MVP feature-complete** |
| **Sprint 5** — Hardening, UAT, go-live | 08.02 – 21.02 | `v1.0.0` in production at the school |
| Pilot period | 22.02 – end of semester | Bug fixes, first package (PKG-01) |

Re-plan at the end of every sprint with actual hours spent.

## 3. Sprint plans

### Sprint 0 — Cleanup (06.12) ✅
**Goal:** remove leftovers of earlier work before real development starts.

| # | Item | Refs | Status |
|---|---|---|---|
| 1 | Stop tracking `node_modules/` and `.angular/cache` (22 585 files); one root `.gitignore` | 10 §1 | ✅ |
| 2 | Rename `talk2teach/` → `backend/`, `talk2teach_front/` → `frontend/` | 10 §1 | ✅ |
| 3 | Remove unused `AdminProfile` entity/repository/mapper/DTO | GAP-13 | ✅ |
| 4 | DB credentials from env variables, `.env.example`, `docker-compose.yml` for local Postgres | GAP-20 | ✅ |
| 5 | Target Java 21 in `pom.xml` (was 25) | ADR-0003 | ✅ |
| 6 | Documentation in `docs/`, new README | — | ✅ |
| 7 | Local only (Marko): drop old DBs `talk2teach`, `talk2teach_v2`; archive *Talk2Teach OLD* after Sprint 4 | 06 §4 | ⏳ |

### Sprint 1 — Foundation & security (07.12 – 20.12)
**Goal:** a parent can register and log in; a teacher created by the admin logs in and changes the password; every existing endpoint is protected and uses the token identity. CI is green.

| # | Item | Refs | Size |
|---|---|---|---|
| 1 | ~~Repo restructure, `.env.example`, `.gitignore`, README~~ → done in Sprint 0 | 10 §1 | — |
| 2 | `application.yml` + profiles, `AppProperties`, `Clock` | GAP-21 | S |
| 3 | Flyway `V001__init.sql` with the new schema; `ddl-auto=validate`; dev seed | GAP-11…16, GAP-19 | M |
| 4 | Entities updated to [03](03-domain-model.md) (email login, no AdminProfile, `@ElementCollection`, no `@Data`) | GAP-11…15 | M |
| 5 | Error model: `ErrorCode`, `ApiException`, handler | GAP-22 | S |
| 6 | Spring Security + JWT + BCrypt + `CurrentUser` + `PasswordChangeFilter` + admin bootstrap | GAP-01, GAP-02, FR-ADM-10 | L |
| 7 | US-01 register parent, US-02 login (+lockout S), US-03 forced change, `/auth/me` | FR-AUTH-* | M |
| 8 | Refactor all controllers to "me" endpoints ([05 §5](05-api-contract.md#5-mapping-from-current-endpoints)); remove leaking endpoints | GAP-03, GAP-04, GAP-05 | M |
| 9 | `POST /admin/teachers`, `/admin/admins`, reset password, user list | FR-ADM-01…04 | M |
| 10 | Testcontainers base; TC-01…09, TC-40, TC-42, TC-SEC-01…03 | 09 | M |
| 11 | `backend-ci.yml`, branch protection, Dependabot | 10 §4 | S |

Marko's time: **~12–18 h** (review, running, Spring Security understanding).

### Sprint 2 — Scheduling core (21.12 – 10.01)
**Goal:** the whole booking domain works correctly through Swagger, including concurrency.

| # | Item | Refs | Size |
|---|---|---|---|
| 1 | Slot status model + `@Version`; meeting fields (`cancelledBy`, reason, snapshots); partial unique index | ADR-0007, GAP-08, GAP-16 | M |
| 2 | `SlotGenerator` + batch endpoint with `dryRun` + single slot + delete rules | FR-SLOT-01…04, BR-10…15 | M |
| 3 | Directory: search, subjects, free-slot counts; available slots for parents | FR-DIR-01/02, FR-SLOT-05 | S |
| 4 | Booking with BR-16…21 | FR-MEET-01, GAP-06, GAP-07 | M |
| 5 | Cancel by parent / teacher / admin; my meetings; teacher journal | FR-MEET-02…05, GAP-09 | M |
| 6 | Completion job with clock, on-startup run | FR-MEET-06, GAP-24 | S |
| 7 | Deactivate / reactivate with cascade rules | FR-ADM-05, BR-25, BR-26, GAP-18 | M |
| 8 | Profiles: parent + children CRUD, teacher profile, change password | FR-PROF-*, FR-AUTH-05 | S |
| 9 | Tests TC-10…32, TC-43, TC-44, TC-SEC-02, 04…06 | 09 | M |

Marko's time: **~10–15 h** (holidays).

### Sprint 3 — Frontend: auth & parent + first deploy (11.01 – 24.01)
**Goal:** a parent can do everything from a phone on the demo URL.

| # | Item | Refs | Size |
|---|---|---|---|
| 1 | Angular skeleton: structure, routes, Bootstrap, env config, `AuthStore`, interceptors, guards, error mapping | 07 §2–6 | M |
| 2 | Login, register (stepper), change password — ported from OLD | US-01…03 | M |
| 3 | Teacher list + card, teacher detail with slots and booking — ported from OLD | US-05, US-06 | L |
| 4 | My meetings + cancel; parent profile with children | US-07, US-13 | M |
| 5 | `frontend-ci.yml`; Dockerfile backend; Render + Neon + Cloudflare Pages; demo env with seed | 10 §4–5 | M |
| 6 | Vitest for guards, interceptors, validators | 09 | S |

Marko's time: **~12–18 h**.

### Sprint 4 — Frontend: teacher & admin (25.01 – 07.02)
**Goal:** MVP feature-complete; mom uses it with test parents.

| # | Item | Refs | Size |
|---|---|---|---|
| 1 | Journal (day/week, phone link, cancel with reason) — ported from OLD dashboard | US-08, US-09 | M |
| 2 | Slot manager with preview, delete, day overview — ported from OLD | US-04 | M |
| 3 | Teacher profile | US-13 | S |
| 4 | Admin: users list/detail, create staff, reset, deactivate | US-10…12 | M |
| 5 | Navbar by role, empty/loading states, cold-start hint, mobile pass | 07 §4 | S |
| 6 | Production environment + backups workflow + restore test | 10 §5–6, NFR-REL-01 | M |

Marko's time: **~12–18 h**.

### Sprint 5 — Hardening, UAT, go-live (08.02 – 21.02)
**Goal:** `v1.0.0` used by real teachers and parents.

| # | Item | Refs | Size |
|---|---|---|---|
| 1 | Should-items if time: lockout, FR-DIR-03, FR-ADM-06…09, admin actions log | 02 | M–L |
| 2 | Privacy notice text approved by school; security checklist | 08 §5–6 | S |
| 3 | Manual release checklist; UAT session at school; fix `uat` issues | 09 §4–5 | M |
| 4 | Accounts moved to school e-mail; runbook printed; handover | 10 §7–8 | S |
| 5 | Portfolio: README with screenshots/GIF, demo credentials, architecture image | — | S |

Marko's time: **~10–15 h** (+ the UAT session at school).

## 4. Estimates & scenarios

| | Marko's hours (with AI writing code) | Traditional solo estimate |
|---|---|---|
| Sprint 1 | 12–18 | 20–30 |
| Sprint 2 | 10–15 | 15–25 |
| Sprint 3 | 12–18 | 20–30 |
| Sprint 4 | 12–18 | 20–30 |
| Sprint 5 | 10–15 | 10–15 |
| **MVP total** | **≈ 55–85 h** | ≈ 85–130 h |

| Scenario | Hours / week | v1.0 at school |
|---|---|---|
| Optimistic | 15 | early February 2027 (sprints shorter than planned) |
| **Expected** | **8–10** | **end of February 2027** (plan above) |
| Pessimistic | 5 | April 2027 → use the cut list |

Overall difficulty: **5/10**. Hardest parts: Spring Security + JWT (7/10), first deploy on free hosting (6–7/10), concurrency in booking (6/10). The rest is standard CRUD and UI work.

## 5. Cut list (in this order, if behind schedule)

1. FR-ADM-07 school-wide meetings overview
2. FR-DIR-03 homeroom teachers first
3. `admin_actions` log
4. FR-ADM-06 change e-mail (admin can deactivate + recreate)
5. FR-AUTH-07 lockout (keep generic errors and BCrypt)
6. Separate `demo` environment (use prod before go-live as demo)
7. FR-ADM-08 rollover → must be done before **September 2027**, so it becomes the first post-MVP item
8. FR-ADM-09 erasure → manual SQL by Marko on request until implemented

Never cut: security (GAP-01…04), BR-16…BR-23, backups, privacy notice.

## 6. Extension packages (after v1.0)

Ordered by expected value for the school. Each package is a mini-project with its own issues.

| ID | Package | Value | Size |
|---|---|---|---|
| PKG-01 | **E-mail notifications** (booked / cancelled) via free SMTP tier, async listener | High — parents learn about teacher cancellations | M |
| PKG-02 | Password reset via e-mail link | High — removes admin work | S |
| PKG-03 | Online consultations (Meet/Zoom link per slot) | Medium | S |
| PKG-04 | Data retention job (delete meetings > 2 years) | Privacy | S |
| PKG-05 | Recurring weekly schedule templates | Medium — saves teachers time | M |
| PKG-06 | Reminder e-mail the day before | Medium | S (after PKG-01) |
| PKG-07 | Subject dictionary managed by admin (no typos in filters) | Low–medium | S |
| PKG-08 | Statistics for the administration (meetings per teacher/class/month) | Low | M |
| PKG-09 | Printable / PDF daily journal for teachers | Medium — some teachers prefer paper | S |
| PKG-10 | Google sign-in | Low | M |
| PKG-11 | Refresh tokens in httpOnly cookie | Security hardening | M |
| PKG-12 | PWA (install on phone, offline journal view) | Low | M |
| PKG-13 | Telegram bot notifications | Medium (parents use Telegram more than e-mail) | M |

## 7. Task breakdown per user story (BE / FE)

Each user story is split into backend (`BE`) and frontend (`FE`) tasks. Task ID format: `US-nn-BE-n` / `US-nn-FE-n` — used as the GitHub issue title prefix; every task below exists as an issue in the sprint's milestone. Size: S ≤ 2 h, M ≤ 5 h, L ≤ 1 day ([11 §2](11-process.md#2-board)). Sprint = when it is planned in §3.

### 7.1 Foundation tasks (not tied to one story)

| ID | Area | Task | Sprint | Size |
|---|---|---|---|---|
| F-BE-1 | BE | Config: `application.yml`, profiles, env vars, `AppProperties`, `Clock` (GAP-20, GAP-21) | 1 | S |
| F-BE-2 | BE | Flyway `V001__init.sql` + dev seed; entities aligned with 03 (GAP-11…16, GAP-19) | 1 | M |
| F-BE-3 | BE | Error model: `ErrorCode`, `ApiException`, `GlobalExceptionHandler` (GAP-22) | 1 | S |
| F-BE-4 | BE | Spring Security: JWT service + filter, BCrypt, `CurrentUser`, `PasswordChangeFilter`, CORS (GAP-01, GAP-02) | 1 | L |
| F-BE-5 | BE | Admin bootstrap from env (FR-ADM-10) | 1 | S |
| F-BE-6 | BE | Testcontainers base + test data builders; authorization matrix test TC-SEC-01…03 | 1 | M |
| F-FE-1 | FE | New structure (core/shared/features), routes, Bootstrap, environments, API URL token | 3 | M |
| F-FE-2 | FE | `AuthStore`, `authInterceptor`, `errorInterceptor`, guards (auth, role, password-change) | 3 | M |
| F-FE-3 | FE | `error-messages.ts`, toast, confirm-dialog, loading/empty states, navbar by role (from OLD) | 3 | M |
| F-FE-4 | FE | TypeScript models for all DTOs of 05 §4 | 3 | S |
| F-FE-5 | FE | Vitest for guards, interceptors, validators, error mapping | 3 | S |
| F-BE-7 | BE | Refactor existing controllers to "me" endpoints, remove leaking endpoints, fix `/api/api/auth` (GAP-03, GAP-04, GAP-05; 05 §5) | 1 | M |
| S-BE-1 | BE | Should-items: FR-DIR-03 homeroom first, FR-ADM-06 change e-mail, FR-ADM-07 meetings overview, FR-ADM-09 erasure, `admin_actions` log | 5 | L |

### 7.1b DevOps / project tasks

| ID | Area | Task | Sprint | Size |
|---|---|---|---|---|
| OPS-1 | DevOps | `backend-ci.yml` (`./mvnw verify`), branch protection on `master`, Dependabot | 1 | S |
| OPS-2 | DevOps | `frontend-ci.yml` (`npm ci`, test, build) | 3 | S |
| OPS-3 | DevOps | Backend Dockerfile; Render + Neon + Cloudflare Pages; demo environment with seed data | 3 | M |
| OPS-4 | DevOps | Production environment, daily encrypted backup workflow, restore test (NFR-REL-01) | 4 | M |
| OPS-5 | Docs | Privacy notice (uk) approved by school; security checklist 08 §6 | 5 | S |
| OPS-6 | Project | Manual release checklist + UAT session at school; fix `uat` issues | 5 | M |
| OPS-7 | Project | Handover: hosting accounts on school e-mail, printed runbook, sealed backup passphrase | 5 | S |
| OPS-8 | Docs | Portfolio README: screenshots/GIF, demo credentials, architecture image | 5 | S |

### 7.2 Per user story

| US | ID | Area | Task | Sprint | Size |
|---|---|---|---|---|---|
| **US-01** Parent registration | US-01-BE-1 | BE | `POST /auth/register-parent`, normalisation (e-mail, phone, class `7-А`), BR-01…05; TC-01…05 | 1 | M |
| | US-01-FE-1 | FE | Register stepper (own data → children → consent), class/phone/password validators (port from OLD) | 3 | M |
| **US-02** Login | US-02-BE-1 | BE | `POST /auth/login`, `GET /auth/me`, generic 401; TC-06 | 1 | S |
| | US-02-BE-2 | BE | Lockout after 5 failures (BR-07, S); TC-07 | 5 | S |
| | US-02-FE-1 | FE | Login page (port from OLD, remove fake login), redirect by role, logout | 3 | S |
| **US-03** Forced password change | US-03-BE-1 | BE | `POST /auth/change-password`, `mustChangePassword` flow (BR-03, BR-08); TC-08, TC-09 | 1 | S |
| | US-03-FE-1 | FE | Change-password page + `passwordChangeGuard` | 3 | S |
| **US-04** Teacher generates slots | US-04-BE-1 | BE | Slot `status` + `@Version` (ADR-0007) | 2 | S |
| | US-04-BE-2 | BE | Pure `SlotGenerator` + `POST /teachers/me/slots/batch?dryRun` + single slot, BR-10…14; TC-10…15 | 2 | M |
| | US-04-BE-3 | BE | `GET /teachers/me/slots`, delete slot / free slots of a day (BR-15); TC-16, TC-17 | 2 | S |
| | US-04-FE-1 | FE | Slot manager: form → preview → create; day overview with status colours; delete (port from OLD) | 4 | M |
| **US-05** Find a teacher | US-05-BE-1 | BE | `GET /teachers` (name, subject, active only), `/teachers/subjects`, `/teachers/{id}`, free-slot count; TC-SEC-04 | 2 | S |
| | US-05-FE-1 | FE | Teacher list + filters + teacher card (port from OLD) | 3 | M |
| **US-06** Book a slot | US-06-BE-1 | BE | `GET /teachers/{id}/available-slots` (≥ now + 2 h) | 2 | S |
| | US-06-BE-2 | BE | `POST /meetings` with BR-16…21, snapshots, partial unique index, 409 mapping (GAP-06…08); TC-20…26 | 2 | L |
| | US-06-FE-1 | FE | Teacher detail: week picker, slots by day, booking panel (child, message), 409 → reload (port from OLD booking-form) | 3 | L |
| **US-07** Parent cancels | US-07-BE-1 | BE | `GET /parents/me/meetings`, `POST /meetings/{id}/cancel` for parent (BR-22); TC-27…29, TC-32 | 2 | M |
| | US-07-FE-1 | FE | My meetings: upcoming/past tabs, status badges, cancel with confirm (port from OLD) | 3 | M |
| **US-08** Teacher journal | US-08-BE-1 | BE | `GET /teachers/me/meetings?from&to&status` with `JOIN FETCH`, phone visibility rule; TC-SEC-05 | 2 | S |
| | US-08-FE-1 | FE | Journal: day/week, table on desktop / cards on mobile, `tel:` link (port from OLD dashboard) | 4 | M |
| **US-09** Teacher cancels | US-09-BE-1 | BE | Cancel by teacher with reason, slot → CLOSED (BR-23); TC-30 | 2 | S |
| | US-09-FE-1 | FE | Cancel dialog with reason in journal; reason shown in parent's "My meetings" | 4 | S |
| **US-10** Admin creates teacher | US-10-BE-1 | BE | `POST /admin/teachers`, `POST /admin/admins`, temp password, BR-09 homeroom; `PATCH /admin/teachers/{id}`; TC-40, TC-41 | 1 | M |
| | US-10-FE-1 | FE | Create-staff page + "password shown once" dialog with copy | 4 | M |
| **US-11** Admin resets password | US-11-BE-1 | BE | `POST /admin/users/{id}/reset-password`; TC-42 | 1 | S |
| | US-11-FE-1 | FE | Users list (filters, paging) + user detail with reset button | 4 | M |
| **US-12** Admin deactivates | US-12-BE-1 | BE | Deactivate/reactivate with cascade (BR-25, BR-26), remove hard delete (GAP-18); TC-43, TC-44 | 2 | M |
| | US-12-FE-1 | FE | Deactivate/reactivate in user detail, confirm shows number of meetings cancelled | 4 | S |
| **US-13** Profile | US-13-BE-1 | BE | `GET/PATCH /parents/me`, children CRUD (`LAST_CHILD`), `GET/PATCH /teachers/me` | 2 | M |
| | US-13-FE-1 | FE | Parent profile with children; teacher profile with subjects/rooms chips; link to change password | 4 | M |
| **US-14** Year rollover (S) | US-14-BE-1 | BE | `RolloverService`, preview + run, once per year, `admin_actions` log (BR-27); TC-45 | 5 | M |
| | US-14-FE-1 | FE | Rollover page: preview numbers, type the year to confirm | 5 | S |
| **US-15** Auto completion | US-15-BE-1 | BE | Completion job with `Clock`, cron from config, run on startup (BR-24, GAP-24); TC-31 | 2 | S |
| | US-15-FE-1 | FE | Status badge "Відбулася" (part of shared `status-badge`) | 3 | S |

### 7.3 Totals

| Area | Tasks | Approx. size |
|---|---|---|
| Backend (F-BE + S-BE + US-BE) | 8 + 19 = 27 | ≈ 45–60 h of AI coding + review |
| Frontend (F-FE + US-FE) | 5 + 15 = 20 | ≈ 35–50 h of AI coding + review |
| DevOps / project (OPS) | 8 | ≈ 15–20 h |

Backend tasks of a story are done **before** its frontend tasks; FE tasks can start as soon as the endpoint exists in Swagger.
