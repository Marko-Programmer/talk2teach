# 07 — Frontend Guide

The Angular single-page application. API: [05](05-api-contract.md). UI language: Ukrainian ([ADR-0013](adr/0013-ui-language.md)).

## 1. Stack and principles

| Topic | Choice |
|---|---|
| Framework | Angular 21, **standalone components**, new control flow (`@if`, `@for`) |
| State | Angular **signals** for local and app state (`AuthStore`); RxJS for HTTP |
| Styling | Bootstrap 5.3 (already in `package.json`) + SCSS per component; no second UI library |
| Forms | Reactive forms with typed `FormGroup`s; shared validators mirror backend rules |
| HTTP | `HttpClient` with functional interceptors |
| Tests | Vitest (already configured) |

Principles:
1. **Mobile first.** Parents use phones. Every screen must work at 360 px width.
2. **The backend is the authority.** Frontend validation is for comfort; always handle a backend error for the same rule.
3. **No business logic in components.** Components call services; services call the API.
4. **Ukrainian texts in templates**, English identifiers in code.

## 2. Folder structure

```
frontend/src/app/                    (today: talk2teach_front/ — renamed in Sprint 1)
├── app.config.ts, app.routes.ts
├── core/
│   ├── auth/           auth.store.ts, auth.service.ts, auth.interceptor.ts, guards.ts
│   ├── http/           error.interceptor.ts, error-messages.ts (code → uk text), api-url.token.ts
│   ├── api/            parent.api.ts, teacher.api.ts, meeting.api.ts, admin.api.ts
│   └── models/         TypeScript interfaces = DTOs from 05 §4
├── shared/
│   ├── components/     navbar, teacher-card, meeting-card, status-badge, confirm-dialog,
│   │                   empty-state, loading, week-picker
│   ├── pipes/          uk-date, phone, meeting-status
│   └── validators/     class-group, phone, password
└── features/
    ├── auth/           login, register, change-password
    ├── parent/         teacher-list, teacher-detail (slots + booking), my-meetings, parent-profile
    ├── teacher/        journal, slot-manager, teacher-profile
    └── admin/          users, user-detail, create-staff, rollover
```

## 3. Routes

| Path | Component | Guard | Req. |
|---|---|---|---|
| `/login` | Login | guest | FR-AUTH-02 |
| `/register` | Register | guest | FR-AUTH-01 |
| `/change-password` | ChangePassword | auth | FR-AUTH-05/06 |
| `/` | redirect by role: parent → `/teachers`, teacher → `/journal`, admin → `/admin/users` | auth | — |
| `/teachers` | TeacherList | role P | FR-DIR-01 |
| `/teachers/:teacherId` | TeacherDetail (free slots + booking) | role P | FR-SLOT-05, FR-MEET-01 |
| `/my-meetings` | MyMeetings | role P | FR-MEET-02/03 |
| `/profile` | ParentProfile / TeacherProfile (by role) | role P, T | FR-PROF-* |
| `/journal` | Journal | role T | FR-MEET-04/05 |
| `/slots` | SlotManager | role T | FR-SLOT-01…04 |
| `/admin/users` | Users | role A | FR-ADM-03 |
| `/admin/users/:id` | UserDetail | role A | FR-ADM-04/05/06 |
| `/admin/create` | CreateStaff | role A | FR-ADM-01/02 |
| `/admin/rollover` | Rollover | role A | FR-ADM-08 |
| `**` | NotFound | — | — |

Guards:
- `authGuard` — token present and not expired, otherwise `/login?returnUrl=…`.
- `roleGuard(roles)` — role from `AuthStore`.
- `passwordChangeGuard` — if `mustChangePassword`, everything except `/change-password` redirects there (BR-08).

## 4. Screens

Short description of each screen; wireframes can be added later in `docs/diagrams/wireframes/`.

| Screen | Content | Main actions |
|---|---|---|
| **Login** | E-mail, password, link "Зареєструватися (для батьків)" | Log in |
| **Register** | Step 1: own data + password. Step 2: children (add/remove rows). Step 3: privacy notice checkbox | Create account |
| **Teacher list** | Search by name, subject dropdown, cards (name, subjects, room, homeroom class, "12 вільних слотів"). Homeroom teachers of own children first (S) | Open teacher |
| **Teacher detail** | Teacher info; week picker; free slots grouped by day as buttons. On click → booking panel: child select, message (500 chars counter), "Записатися" | Book |
| **My meetings** | Tabs "Майбутні" / "Минулі"; cards with date, time, teacher, room, child, status badge, teacher's cancel reason | Cancel (confirm) |
| **Journal (teacher)** | Day picker (default today) + "Тиждень"; table on desktop / cards on mobile: time, room, parent, phone (`tel:` link), pupil, class, message, status | Cancel with reason |
| **Slot manager** | Form: date, from, to, length, break, room → **preview** list → "Створити"; below: calendar/list of own slots by day with status colours | Generate, add single, delete slot, delete free slots of a day |
| **Profile** | Own data form; parent: children list; teacher: subjects/rooms chips, homeroom class; "Змінити пароль" | Save |
| **Admin users** | Filters (role, active, search), paged table | Open user, create staff |
| **Admin user detail** | Data, status, last login | Reset password (shows temp password once), deactivate/reactivate, change e-mail, edit teacher |
| **Create staff** | Role toggle teacher/admin; teacher fields | Create → dialog with temporary password + copy button |
| **Rollover** | Preview numbers; text field "введіть 2027/2028" | Run |

UX rules:
- Every destructive action uses `confirm-dialog` stating the consequence ("Буде скасовано 3 зустрічі").
- Loading states on every list; empty states with a hint ("Вчитель ще не відкрив час для запису").
- Dates shown as `пн, 14 грудня · 15:00–15:15`.
- After a `409 SLOT_NOT_AVAILABLE` the slot list reloads automatically.

## 5. Auth handling

- `AuthStore` keeps `token`, `expiresAt`, `user` as signals; persisted in `localStorage` (trade-off in [08 §2](08-security-and-privacy.md#2-authentication)).
- `authInterceptor` adds `Authorization` header to API calls only (not to third-party URLs).
- `errorInterceptor`: `401` → clear store, go to `/login`; `403 PASSWORD_CHANGE_REQUIRED` → `/change-password`; other errors → toast with mapped text, rethrow for component handling.
- On app start: if a token exists and is not expired → `GET /auth/me` to refresh the user.

## 6. Error messages

`core/http/error-messages.ts` maps API `code` to Ukrainian text. Field errors from `VALIDATION_FAILED` are shown under the inputs.

| code | Text (uk) |
|---|---|
| `INVALID_CREDENTIALS` | Невірний e-mail або пароль. |
| `ACCOUNT_LOCKED` | Забагато невдалих спроб. Спробуйте через 15 хвилин. |
| `EMAIL_TAKEN` | Цей e-mail вже зареєстровано. Увійдіть або скористайтеся іншим. |
| `PASSWORD_POLICY` | Пароль: 8–64 символи, щонайменше одна літера та одна цифра. |
| `OLD_PASSWORD_INCORRECT` | Поточний пароль введено неправильно. |
| `SLOT_NOT_AVAILABLE` | Цей час щойно зайняли або запис уже закрито. Оберіть інший. |
| `DUPLICATE_MEETING` | Ви вже записані до цього вчителя на цей день для цієї дитини. |
| `MEETING_LIMIT` | У вас забагато запланованих зустрічей. Скасуйте непотрібні. |
| `MEETING_NOT_CANCELLABLE` | Цю зустріч уже не можна скасувати. |
| `SLOT_OVERLAP` | Деякі слоти перетинаються з уже створеними: {times}. |
| `SLOT_BOOKED` | На цей слот вже записані. Спочатку скасуйте зустріч. |
| `HOMEROOM_TAKEN` | У цього класу вже є класний керівник. |
| `LAST_CHILD` | Має залишитися хоча б одна дитина. |
| `LAST_ADMIN` | Не можна вимкнути останнього адміністратора. |
| `FORBIDDEN` | У вас немає доступу до цієї дії. |
| `NOT_FOUND` | Не знайдено. Можливо, дані вже змінилися — оновіть сторінку. |
| `INTERNAL_ERROR` / network | Щось пішло не так. Спробуйте ще раз за хвилину. |

Cold start: if a request takes > 5 s, show "Сервер прокидається, це може зайняти до хвилини…" ([ADR-0012](adr/0012-free-hosting.md)).

## 7. Reusing the old prototype ("Talk2Teach OLD")

The old Angular app has finished screens. They are **copied and adapted**, not rewritten ([ADR-0014](adr/0014-reuse-old-frontend.md)).

| OLD component | New location | Changes needed |
|---|---|---|
| `features/auth/login` | `features/auth/login` | Real login via `AuthService`; remove auto-login as user 1/2 |
| `features/auth/register` | `features/auth/register` | Parent only; children rows; privacy checkbox; class validator |
| `features/parent/teacher-list` + `shared/teacher-card` | same | `TeacherSummaryResponse`; subject filter |
| `features/parent/booking-form` | `features/parent/teacher-detail` | `SlotResponse` / `MeetingCreateRequest`; child select; 409 handling |
| `features/parent/my-appointments` | `features/parent/my-meetings` | `MeetingResponse`; statuses; cancel reason |
| `features/teacher/dashboard` | `features/teacher/journal` | Day/week filter; phone link; cancel with reason |
| `features/teacher/slot-manager` | `features/teacher/slot-manager` | Batch request + preview; statuses |
| `shared/components/navbar` | same | Menu by role, logout |
| `core/services/*`, `core/models/*` | `core/api`, `core/models` | Rewritten against [05](05-api-contract.md) |
| SCSS of all components | kept | Align with Bootstrap variables |

Delete after migration: `firebase info.txt`, `database.rules.json`, fake-login code.
