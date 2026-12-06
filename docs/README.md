# Talk2Teach — Project Documentation

> Single source of truth for the Talk2Teach project.
> If code and documentation disagree, one of them is a bug — open an issue.

| | |
|---|---|
| **Project** | Talk2Teach — booking parent–teacher consultations at school |
| **Pilot client** | Lyceum No. 28 (volunteer project, no budget) |
| **Author** | Marko Zhenchuk (with an AI pair-programmer writing most of the code) |
| **Status** | Backend core exists, security and frontend missing — documentation v0.1 |
| **Last update** | 2026-12-05 |

---

## 1. How to use this documentation

| I am… | Start with |
|---|---|
| New to the project | [01 Project overview](01-project-overview.md) → [02 Requirements](02-requirements.md) |
| Writing backend code | [03 Domain model](03-domain-model.md) → [05 API contract](05-api-contract.md) → [06 Backend guide](06-backend-guide.md) |
| Writing frontend code | [05 API contract](05-api-contract.md) → [07 Frontend guide](07-frontend-guide.md) |
| Deploying or maintaining it at the school | [10 DevOps](10-devops.md) → section *Runbook* |
| Planning the next piece of work | [12 Roadmap](12-roadmap.md) → [11 Process](11-process.md) |
| Wondering *why* something is done a certain way | [ADR index](adr/README.md) |

## 2. Table of contents

| # | Document | Content |
|---|---|---|
| 01 | [Project overview](01-project-overview.md) | Problem, vision, users, scope, MVP, constraints, success criteria |
| 02 | [Requirements](02-requirements.md) | Functional & non-functional requirements, business rules, user stories |
| 03 | [Domain model](03-domain-model.md) | Entities, data dictionary, enums, state machines, ER diagram |
| 04 | [Architecture](04-architecture.md) | System overview, layers, key flows (sequence diagrams) |
| 05 | [API contract](05-api-contract.md) | Conventions, error format, all endpoints and DTOs |
| 06 | [Backend guide](06-backend-guide.md) | Packages, coding rules, migrations, **gap analysis of the current code** |
| 07 | [Frontend guide](07-frontend-guide.md) | Structure, routes, screens, reuse of the old prototype |
| 08 | [Security & privacy](08-security-and-privacy.md) | Authentication, authorization matrix, children's personal data |
| 09 | [Testing](09-testing.md) | Strategy, test cases, acceptance testing with the school |
| 10 | [DevOps](10-devops.md) | Repository, CI, hosting, configuration, backups, runbook |
| 11 | [Process](11-process.md) | How work flows from issue to deploy, Definition of Done |
| 12 | [Roadmap](12-roadmap.md) | Sprint plan, estimates, cut list, extension packages |
| — | [ADR](adr/README.md) | Architecture Decision Records |

## 3. Documentation rules

1. **One fact — one place.** Field definitions live only in [03](03-domain-model.md); endpoints and DTOs only in [05](05-api-contract.md). Other documents link, they do not copy.
2. **Everything has an ID** so it can be referenced from issues, commits and tests:

   | Prefix | Meaning | Defined in |
   |---|---|---|
   | `FR-xxx-nn` | Functional requirement | 02 |
   | `NFR-xxx-nn` | Non-functional requirement | 02 |
   | `BR-nn` | Business rule | 02 |
   | `US-nn` | User story | 02 |
   | `TC-nn` | Test case | 09 |
   | `GAP-nn` | Known problem in the existing code | 06 |
   | `ADR-nnnn` | Architecture decision | adr/ |
   | `PKG-nn` | Extension package (post-MVP feature set) | 12 |

3. **Docs change together with code.** A PR that changes an entity, an endpoint or a business rule updates 03 / 05 / 02 in the same PR.
4. **IDs are never reused.** A removed requirement is marked ~~struck through~~ with a note, not deleted.
5. Diagrams are written in **Mermaid** (rendered natively by GitHub).
6. Language: **English** for docs, code, identifiers and commits. The **user interface is in Ukrainian** ([ADR-0013](adr/0013-ui-language.md)).
7. Markers used in tables: **M** = must (MVP), **S** = should (MVP if time allows), **C** = could (extension package `PKG-nn`).

## 4. Glossary

Ukrainian terms are given in brackets because the system is used in a Ukrainian school.

| Term | Meaning |
|---|---|
| **User** | Login identity: email + password + role. Every person who can sign in has exactly one. |
| **Role** | `ADMIN`, `TEACHER` or `PARENT`. One user has exactly one role. |
| **Admin** (*адміністратор*) | School staff member (deputy principal, secretary, IT teacher) who manages accounts. |
| **Teacher** (*вчитель*) | Staff member who offers consultation time. Has a teacher profile. |
| **Parent** (*батько / мати / опікун*) | Legal guardian of one or more pupils. Has a parent profile. |
| **Child / pupil** (*дитина / учень*) | A pupil registered by a parent. Not a user — pupils do not sign in. |
| **Class group** (*клас*) | Grade number + letter, e.g. `7-А`. Stored on the child. |
| **Homeroom teacher** (*класний керівник*) | Teacher responsible for one class group. Optional field of the teacher profile. |
| **Classroom** (*кабінет*) | Physical room where a consultation takes place, e.g. `214`. |
| **Time slot** (*часовий слот*) | A period of time (e.g. 15:00–15:15) when a teacher is available for one consultation. |
| **Slot batch** | Several consecutive slots generated at once from a time range ([ADR-0008](adr/0008-slot-generation-from-range.md)). |
| **Meeting / consultation** (*зустріч / консультація*) | A booking of one slot by one parent for one child. |
| **Booking** | The act of creating a meeting on a free slot. |
| **Cancellation reason** | Free text that the teacher must give when cancelling a meeting. |
| **Academic year rollover** (*перехід на новий навчальний рік*) | Yearly operation: every class group moves up one grade, graduates are archived. |
| **Deactivation** | Disabling a user without deleting history ([ADR-0010](adr/0010-deactivation-instead-of-delete.md)). |

## 5. Changelog

| Version | Date | Change |
|---|---|---|
| 0.1 | 2026-12-05 | Initial documentation set, based on the existing code and the March 2026 description |
