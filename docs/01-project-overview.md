# 01 — Project Overview

## 1. Problem

Twice a year (and whenever a problem comes up) parents need to talk to teachers. Today this is organised through phone calls, messenger chats and handwritten lists:

- parents do not know when a teacher is free or in which classroom they sit;
- teachers get messages at random times and keep their schedule in their head or on paper;
- on "open-door days" parents queue in corridors because nobody knows who comes when;
- there is no single list of who has booked whom, so the homeroom teacher and the administration have no overview.

## 2. Vision

Talk2Teach is a small web application where **teachers publish their free consultation time** and **parents book it online** in a few clicks. Everybody sees the same, always up-to-date schedule.

It is built as a volunteer project for Lyceum No. 28 and, at the same time, as a portfolio project that demonstrates professional engineering practices. Both goals shape the design: it must be **cheap (free) to run, easy to hand over** and **simple enough that the school can live with it without a developer**.

## 3. Users and value

| User | Main need | Talk2Teach provides |
|---|---|---|
| **Parent** | Talk to a teacher without phone tag | List of teachers with subjects and classrooms; free slots; online booking with a short message; overview and cancellation of own bookings |
| **Teacher** | Control when and where consultations happen | Generate slots from a time range in seconds; a journal of who comes when (parent, phone, pupil, class, reason); cancel with a reason |
| **Admin** (school staff) | Keep the system tidy without a programmer | Create teacher/admin accounts, reset passwords, deactivate users, yearly class rollover |
| **Marko (author)** | Portfolio + helping the school | Realistic full-stack project with security, tests, CI, deploy and documentation |

## 4. Goals

| ID | Goal | Measured by |
|---|---|---|
| G-1 | Parents can book a consultation online | US-05…US-08 pass acceptance tests at the school ([09](09-testing.md)) |
| G-2 | Teachers spend < 2 minutes per week on scheduling | Slot generation from a range ([FR-SLOT-01](02-requirements.md)) |
| G-3 | Runs for free | Monthly hosting bill = 0 ([ADR-0012](adr/0012-free-hosting.md)) |
| G-4 | Survives without its author | All yearly tasks doable from the admin panel; runbook in [10](10-devops.md) |
| G-5 | Portfolio quality | CI green, tests on business rules, docs, ADRs, public demo |

## 5. Scope

### 5.1 In scope (MVP)

- Parent self-registration with one or more children; login with email + password
- Admin creates teacher and admin accounts; first login forces a password change
- Teacher profile: subjects, classrooms, homeroom class
- Teacher generates time slots from a range (e.g. Mon 15:00–17:00, 15 min each) and deletes free slots
- Parent searches teachers (name, subject), sees free future slots and books one for a specific child with a message
- Parent cancels own booking; teacher cancels a booking **with a reason** that the parent sees
- Teacher journal: meetings per day with parent name, phone, pupil, class and message
- Meetings automatically become *completed* after their end time
- Personal cabinet: view/edit own data, change password
- Admin: list/search users, create staff accounts, reset password, deactivate/reactivate
- Security: JWT, BCrypt, role-based access, ownership checks, login throttling
- Free hosting, CI, automated backups, runbook

The full list is in [02 Requirements](02-requirements.md).

### 5.2 Out of scope for MVP (planned as extension packages, see [12](12-roadmap.md))

- E-mail notifications and reminders (PKG-01, PKG-06)
- Password reset by e-mail (PKG-02) — in MVP the admin resets passwords
- Online consultations with a Meet/Zoom link (PKG-03)
- Recurring weekly schedules (PKG-05)
- Printable/PDF daily journal (PKG-09), statistics for the administration (PKG-08)
- Google sign-in (PKG-10), mobile PWA (PKG-12)

### 5.3 Explicitly never in scope

- Grades, homework, attendance — Talk2Teach is **not** an electronic gradebook
- Chat between parents and teachers (the booking message is one-way and short)
- Pupils as users
- Payments of any kind

## 6. Constraints

| Constraint | Consequence |
|---|---|
| **No budget** | Free-tier hosting only; accept cold starts ([ADR-0012](adr/0012-free-hosting.md)) |
| **No developer at the school** | Every routine task must be possible from the admin UI; one-page runbook; accounts registered on a school e-mail |
| **Real personal data of children** | Data minimisation, consent at registration, deletion on request, backups protected ([08](08-security-and-privacy.md)) |
| **Author's time: 5–15 h/week** | Most code is written by the AI pair-programmer, Marko reviews, tests and integrates; small vertical sprints ([12](12-roadmap.md)) |
| **Non-technical users** | Ukrainian UI, mobile-friendly, at most 3 clicks to book |

## 7. Tech stack (summary)

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), Lombok, springdoc-openapi |
| Database | PostgreSQL, schema managed by Flyway |
| Frontend | Angular 21 (standalone components), Bootstrap 5.3, RxJS |
| Testing | JUnit 5, Mockito, Spring MockMvc, Testcontainers; Vitest on the frontend |
| Ops | GitHub, GitHub Actions, Docker, Render (API), Neon (DB), Cloudflare Pages (SPA) |

Details and reasons: [ADR-0003](adr/0003-technology-stack.md), [04 Architecture](04-architecture.md).

## 8. Success criteria for "done"

The project is **done (v1.0)** when:

1. A real parent can register, find a teacher and book a slot from a phone in under 2 minutes, without help.
2. Three real teachers have used it for one consultation period.
3. The admin (not Marko) has created a teacher account and reset a password using only the UI and the runbook.
4. The system has run for 30 days with daily backups and no data loss.
5. All `M` requirements are implemented and covered by the test cases in [09](09-testing.md).

## 9. History

| Date | Event |
|---|---|
| 03.2026 | First prototype ("Talk2Teach OLD"): Angular UI + simple Spring backend, fake login |
| 23–24.03.2026 | Written description, ERD and activity diagrams (USENSE task) |
| 24–31.03.2026 | Backend rewritten with separate profiles, DTOs, mappers, scheduler; security and frontend not started |
| 03–12.2026 | Project paused |
| 05.12.2026 | Project resumed; this documentation written |
