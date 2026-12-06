# 08 — Security & Privacy

Talk2Teach stores real contact data of parents and the names and classes of children. Security is therefore not optional, even though the project is small and free.

## 1. Threat model (short)

| Threat | Example | Mitigation |
|---|---|---|
| Acting as another user | Changing `userId` in a URL | Identity only from JWT; "me" endpoints; ownership checks in services (NFR-SEC-02) |
| Scraping parents' phone numbers | Listing meetings or parents | Phones visible only to the teacher of that meeting and admins; no "list all" endpoints for non-admins |
| Fake teacher | Someone registers as a teacher | Teachers are created by admins only ([ADR-0005](adr/0005-account-provisioning.md)) |
| Password guessing | Brute force on login | BCrypt, lockout after 5 failures (BR-07), generic error messages |
| Stolen database / backup | Leaked dump | Hashed passwords, encrypted backups, minimal data |
| XSS | Script in a booking message | Angular escapes by default; never use `innerHTML` with user data; messages are plain text |
| Secrets in Git | DB password in properties | Environment variables only; `.env` in `.gitignore`; secret scanning on GitHub |
| Slot hoarding | One parent books everything | BR-18, BR-19 |

## 2. Authentication

- **Stateless JWT** ([ADR-0006](adr/0006-stateless-jwt.md)), HS256, secret ≥ 256 bit from `T2T_JWT_SECRET`.
- Claims: `sub` = user id, `role`, `mcp` (must change password), `iat`, `exp` (8 h).
- On every request the filter also checks that the user is still **active** (one indexed query by id) — deactivation takes effect immediately, without token blacklists.
- Passwords: `BCryptPasswordEncoder` (strength 10). Temporary passwords: 10 chars from `SecureRandom`, alphabet without look-alikes (`0/O`, `1/l/I`).
- Token storage in the browser: `localStorage`. Trade-off: simple and survives reloads; vulnerable if XSS exists — accepted because the app has no third-party scripts and Angular escapes output. Revisit with refresh tokens in an httpOnly cookie if needed (PKG-11).
- Lockout (BR-07) is tracked per user in `users.failed_login_count` / `locked_until`. Login for an unknown e-mail still runs a dummy BCrypt check (same timing).

## 3. Authorization matrix

✔ = allowed, **own** = only own resources, — = denied (403/404).

| Endpoint group | Public | Parent | Teacher | Admin |
|---|---|---|---|---|
| `POST /auth/register-parent`, `/auth/login` | ✔ | — | — | — |
| `GET /auth/me`, `POST /auth/change-password` | — | ✔ | ✔ | ✔ |
| `/parents/me/**` | — | own | — | — |
| `GET /teachers`, `/teachers/{id}`, `/teachers/subjects` | — | ✔ | — | ✔ |
| `GET /teachers/{id}/available-slots` | — | ✔ | — | — |
| `/teachers/me/**` | — | — | own | — |
| `POST /meetings` | — | ✔ | — | — |
| `GET /meetings/{id}` | — | own | own slot | ✔ |
| `POST /meetings/{id}/cancel` | — | own | own slot (+reason) | ✔ (+reason) |
| `/admin/**` | — | — | — | ✔ |
| `/actuator/health` | ✔ | ✔ | ✔ | ✔ |
| Swagger UI | dev only | | | |

Implementation: URL rules in `SecurityConfig` (public vs authenticated, `/admin/**` → ADMIN), `@PreAuthorize` per controller for roles, ownership in services. A `PasswordChangeFilter` returns `403 PASSWORD_CHANGE_REQUIRED` when the token has `mcp = true`, except for `/auth/me` and `/auth/change-password`.

## 4. Transport & web security

- HTTPS everywhere (provided by hosting). HSTS header in production.
- CORS: only `T2T_FRONTEND_ORIGIN` (e.g. `https://talk2teach.pages.dev`), methods `GET, POST, PUT, PATCH, DELETE`, header `Authorization, Content-Type`.
- CSRF protection disabled (stateless API with bearer tokens, no cookies).
- Security headers on the SPA host: `Content-Security-Policy: default-src 'self'; connect-src 'self' <api-origin>`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: same-origin`.
- Request body size limit 100 KB; string lengths limited by validation.

## 5. Personal data (privacy)

> This section is engineering guidance, not legal advice. Before go-live the school administration should confirm it is allowed to process this data (in Ukraine personal data processing is regulated by the Law "On Personal Data Protection").

### 5.1 What is stored and why

| Data | Whose | Why | Visible to |
|---|---|---|---|
| Full name | parent, teacher, admin | Identify who comes / who receives | Teacher: parents who booked them. Parent: teachers |
| E-mail | all users | Login; future notifications | Owner, admins; teacher of a meeting |
| Phone | parent (required), teacher (optional) | Teacher can call if late or cancelled | Teacher of the meeting, admins. **Never** shown to other parents |
| Child full name, class | pupils | Teacher must know which pupil the talk is about | Own parent, teacher of the meeting, admins |
| Booking message | parent | Reason of the visit | Parent, teacher of the meeting, admins |
| Login timestamps, failed attempts | all users | Security | Admins |

**Not** collected: date of birth, address, grades, health data, photos, ID numbers. The booking message field shows a hint: "Не вказуйте медичні чи інші чутливі дані".

### 5.2 Rules
1. **Consent:** registration requires accepting a short privacy notice (Ukrainian, one screen): who processes the data (the school), what, why, how long, how to request deletion. `privacy_accepted_at` is stored.
2. **Minimisation:** see table above; new fields require updating this table in a PR.
3. **Retention:** meetings older than **2 years** are deleted by a yearly job (PKG-04) or, until then, manually by the admin; graduates' children rows are removed at rollover (BR-27).
4. **Right to erasure:** on request the admin deletes a parent (FR-ADM-09, BR-28).
5. **Logs:** no names, phones, e-mails, messages or tokens; use ids.
6. **Backups:** encrypted (GPG, passphrase stored in GitHub Secrets and in a sealed envelope at the school), kept 30 days ([10](10-devops.md)).
7. **Test and demo data** are always fictional. The public portfolio demo uses a **separate database** with generated data.
8. **Accounts of the hosting services** are registered on the school's e-mail, with Marko as a second member, so the school keeps control ([10 §7](10-devops.md#7-ownership-and-handover)).

## 6. Security checklist before go-live

- [ ] GAP-01…GAP-04, GAP-06, GAP-08, GAP-20 closed ([06 §6](06-backend-guide.md#6-gap-analysis-of-the-current-code))
- [ ] All endpoints covered by authorization tests (TC-SEC-*, [09](09-testing.md))
- [ ] `T2T_JWT_SECRET` random, ≥ 32 bytes, different per environment
- [ ] Bootstrap admin password changed after first login
- [ ] Swagger UI disabled in production
- [ ] Dependency check: `mvn versions:display-dependency-updates`, `npm audit` without high/critical
- [ ] Backup restore tested
- [ ] Privacy notice approved by the school administration
