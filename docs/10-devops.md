# 10 — DevOps

## 1. Repository

One Git repository (monorepo), public on GitHub for the portfolio.

```
Talk2Teach/
├── backend/            Spring Boot (renamed from talk2teach/)
├── frontend/           Angular (renamed from talk2teach_front/)
├── docs/               this documentation
├── docker-compose.yml  local stack: postgres + backend + frontend
├── .env.example        all variables, no real values
├── .github/
│   ├── workflows/      backend-ci.yml, frontend-ci.yml, deploy.yml
│   ├── ISSUE_TEMPLATE/ story.md, bug.md
│   └── pull_request_template.md
└── README.md           short pitch, screenshots, how to run, link to docs and demo
```

Git-ignored: `.env`, `target/`, `node_modules/`, `.angular/`, `.idea/`, `*.dump`, `*.gpg`.

The old folder **Talk2Teach OLD** is not part of the repository; after the frontend migration ([07 §7](07-frontend-guide.md#7-reusing-the-old-prototype-talk2teach-old)) it is archived as a zip outside the project.

### Branches
- `main` — always deployable; protected: PR required, CI must pass.
- `feature/<issue>-<short-name>`, `fix/<issue>-<short-name>`, `docs/<short-name>`.
- Squash merge; commit message = PR title in Conventional Commits style: `feat(booking): reject duplicate meeting per day (BR-18)`.
- Releases are Git tags `v0.1.0`, `v0.2.0` … `v1.0.0` with a short changelog in the GitHub release.

## 2. Local development

Prerequisites: JDK 21, Node 22 LTS, Docker Desktop.

```bash
cp .env.example .env               # fill in local values
docker compose up -d postgres      # DB only
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
cd frontend && npm ci && npm start # http://localhost:4200, proxy /api → :8080
# or everything at once:
docker compose up --build
```

Local database: `talk2teach_dev` (created by `docker compose`, or once by hand in your own PostgreSQL: `CREATE DATABASE talk2teach_dev;`).

Profile `dev`: seed data (`R__dev_seed.sql`), Swagger UI on, SQL logging on, CORS for `localhost:4200`.

## 3. Configuration

All environment-specific values are environment variables (12-factor). Defaults for business values are in [03 §5](03-domain-model.md#5-defaults-and-configuration-values).

| Variable | Example | Used by | Secret |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | backend | |
| `T2T_DB_URL` | `jdbc:postgresql://ep-xxx.neon.tech/talk2teach?sslmode=require` | backend | ✔ |
| `T2T_DB_USER` / `T2T_DB_PASSWORD` | | backend | ✔ |
| `T2T_JWT_SECRET` | 32+ random bytes, base64 | backend | ✔ |
| `T2T_FRONTEND_ORIGIN` | `https://talk2teach.pages.dev` | backend (CORS) | |
| `T2T_BOOTSTRAP_ADMIN_EMAIL` / `_PASSWORD` | | backend, first start | ✔ |
| `T2T_TIMEZONE` | `Europe/Kyiv` | backend | |
| `JAVA_TOOL_OPTIONS` | `-Xmx300m -XX:+UseSerialGC -XX:TieredStopAtLevel=1` | backend on 512 MB | |
| `API_URL` | `https://talk2teach-api.onrender.com/api` | frontend build | |

## 4. CI/CD (GitHub Actions)

| Workflow | Trigger | Steps |
|---|---|---|
| `backend-ci.yml` | PR + push to `main`, path `backend/**` | `./mvnw verify` (unit + Testcontainers tests), JaCoCo report artifact |
| `frontend-ci.yml` | PR + push to `main`, path `frontend/**` | `npm ci`, `ng lint` (S), `npm test`, `ng build` |
| `deploy.yml` | push to `main` after CI success | Backend: call Render deploy hook (Render builds the Dockerfile). Frontend: Cloudflare Pages builds from `main` automatically |
| Dependabot | weekly | Maven, npm, GitHub Actions updates |

## 5. Hosting

Chosen in [ADR-0012](adr/0012-free-hosting.md). All free tiers, checked December 2026 — limits change, re-check yearly.

| Part | Service | Notes |
|---|---|---|
| Frontend (static) | Cloudflare Pages | Build `npm run build`, output `dist/frontend/browser`; SPA fallback `/* /index.html 200` in `_redirects` |
| Backend | Render free web service (Docker) | 512 MB RAM, sleeps after ~15 min idle, cold start 30–60 s; health check `/api/actuator/health` |
| Database | Neon free Postgres | ~1 GB storage per project — years of school data; compute scales to zero after idle |
| Uptime monitor (optional) | UptimeRobot / Better Stack free | Alerts Marko + school by e-mail if the site is down |

**Backend Dockerfile** (multi-stage): build with `eclipse-temurin:21-jdk` + Maven wrapper, run on `eclipse-temurin:21-jre-alpine` as non-root user.

**Cold starts:** accepted (NFR-PERF-01). The frontend shows a "server is waking up" hint. During busy consultation weeks a free uptime monitor pinging `/actuator/health` every 10 min can keep it awake — check Render's current terms before relying on this.

**Plan B** if a free tier disappears: one Oracle Cloud Always Free VM or a ~5 USD/month VPS running `docker compose` (same images) — paid by the parents' committee. Moving = restore backup + change env variables + DNS.

Two environments only:
| Env | URL | Data |
|---|---|---|
| `prod` | school URL | real data |
| `demo` (portfolio) | separate Render service + Neon project | fictional seed data, reset weekly |

## 6. Backups

| What | How | Where | Retention |
|---|---|---|---|
| Daily DB dump | GitHub Actions cron 02:30: `pg_dump --format=custom` → `gpg --symmetric` (AES256) | Artifact in a **separate private repo** `talk2teach-backups` | 30 days |
| Before every migration | Same workflow, manual trigger `workflow_dispatch` | same | 30 days |

Restore (tested before go-live and once per semester):
```bash
gpg --decrypt backup-2026-12-14.dump.gpg > backup.dump
pg_restore --clean --no-owner --dbname "$T2T_DB_URL" backup.dump
```

The GPG passphrase is stored in GitHub Secrets **and** printed in a sealed envelope kept by the school administration.

## 7. Ownership and handover

| Asset | Owner account | Second member |
|---|---|---|
| GitHub repo + backups repo | Marko | school IT teacher (collaborator) |
| Cloudflare, Render, Neon | **school e-mail** (e.g. `talk2teach@<school-domain>`) | Marko |
| Domain / subdomain (optional) | school | — |
| Bootstrap admin | deputy principal | — |

A one-page printed copy of the runbook (§8) is handed to the admin together with the envelope.

## 8. Runbook (для адміністратора школи)

> Ця частина написана українською, бо її читатимуть працівники школи.

| Ситуація | Що робити |
|---|---|
| **Новий вчитель** | Адмін-панель → «Створити» → Вчитель → заповнити → передати тимчасовий пароль особисто |
| **Хтось забув пароль** | Адмін-панель → Користувачі → знайти → «Скинути пароль» → передати новий тимчасовий пароль |
| **Вчитель звільнився / у декреті** | Користувачі → «Деактивувати». Його майбутні зустрічі скасуються, батьки побачать причину |
| **Батьки просять видалити їхні дані** | Користувачі → знайти → «Видалити назавжди» |
| **Кінець серпня (новий навчальний рік)** | Адмін-панель → «Новий навчальний рік» → перевірити цифри → ввести рік → підтвердити |
| **Сайт довго відкривається (до 1 хв)** | Це нормально після простою — сервер «прокидається». Почекати |
| **Сайт не відкривається більше 10 хв** | 1) Перевірити інтернет. 2) Написати Марку: … 3) Якщо Марко недоступний — вчитель інформатики: увійти в Render (пошта школи) → сервіс → «Manual Deploy → Deploy latest commit» |
| **Потрібно відновити дані** | Тільки з розробником: інструкція в розділі 6 цього документа |
| **Безкоштовний хостинг закрився** | План Б з розділу 5; кошти ≈ 5 $/міс (батьківський комітет) |

Контакти: Марко Женчук — e-mail / телефон (заповнити перед передачею).
