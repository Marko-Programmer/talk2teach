# 🎓 Talk2Teach

**Book parent–teacher consultations at school in a few clicks.**
Teachers publish their free time, parents book a slot for their child with a short message, everyone sees the same schedule.

Volunteer project for Lyceum No. 28 and a portfolio project. Status: **in development** — see the [roadmap](docs/12-roadmap.md).

## Features (MVP)

| Parent | Teacher | Admin |
|---|---|---|
| Register with children | Generate slots from a time range | Create teacher / admin accounts |
| Find teachers by name or subject | Journal: who comes when, with phone and pupil | Reset passwords |
| Book a free slot, cancel it | Cancel a meeting with a reason | Deactivate users |
| See own meetings and teacher's cancel reason | Edit subjects, classrooms, homeroom class | New academic year rollover |

## Tech stack

**Backend:** Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), PostgreSQL, Flyway, springdoc-openapi
**Frontend:** Angular 21 (standalone, signals), Bootstrap 5.3
**Ops:** Docker, GitHub Actions, Render + Neon + Cloudflare Pages (free tiers)

## Run locally

```bash
cp .env.example .env                 # set T2T_DB_PASSWORD
docker compose up -d postgres        # PostgreSQL on localhost:5432

cd backend && ./mvnw spring-boot:run # API on http://localhost:8080/api, Swagger: /api/swagger-ui.html
cd frontend && npm ci && npm start   # UI on http://localhost:4200
```

Requirements: JDK 21+, Node 24 LTS, Docker.

## Documentation

Everything — requirements, domain model, API contract, security, testing, roadmap and architecture decisions — is in [`docs/`](docs/README.md).

## Repository layout

```
backend/    Spring Boot REST API
frontend/   Angular SPA
docs/       project documentation (start with docs/README.md)
```
