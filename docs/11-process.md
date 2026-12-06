# 11 — Process

Talk2Teach is built by one person. The process is deliberately light, but every change stays traceable: **issue → branch → PR → CI → merge → release**.

## 1. Roles

| Who | Does |
|---|---|
| **Marko** | Product owner and lead developer: decides priorities, reviews and **understands** every change, runs it locally, talks to the school, does releases and UAT |
| **Marko's mother (teacher)** | Domain expert: answers "how does it really work at school?", first test user |
| **School admin** | Acceptance of admin features, owner of production after handover |

> Portfolio rule: every line that gets merged must be explainable in an interview. If something is unclear, simplify it **before** merging.

## 2. Board

One GitHub Projects board "Talk2Teach", linked to the repository, with the `Status` columns:

`Backlog` → `Ready` (clear and ≤ 1 day) → `In Progress` (max 2) → `In Review` (PR open) → `Done`

- **Sprint** = GitHub milestone (`Sprint 0 — Cleanup` … `Sprint 5 — Hardening, UAT, go-live`); one saved view per sprint, filtered by milestone.
- **Labels:** area `backend` / `frontend` / `devops` / `docs`; type `story` / `foundation` / `gap`; size `size:S` (≤ 2 h), `size:M` (≤ 5 h), `size:L` (≤ 1 day — split anything bigger). Later: `bug`, `uat`, `pkg-nn`.
- **Issue titles** are short and say what is built:
  - story tasks: `US-nn [BE] …` / `US-nn [FE] …`, e.g. `US-06 [BE] Book a slot (rules + no double booking)`;
  - other tasks: `[BE] …`, `[FE] …`, `[OPS] …`, `[QA] …`, `[DOCS] …`, e.g. `[OPS] Backend CI on GitHub Actions`.
- The **task ID** from [12 §7](12-roadmap.md#7-task-breakdown-per-user-story-be--fe) (e.g. `US-06-BE-2`, `F-BE-4`) is the first line of the issue description: `Task ID: …`.

## 3. Issue templates

**Story**
```
Title: US-06 Parent books a slot
Requirements: FR-MEET-01, BR-16…BR-21
Acceptance criteria: copied from 02 §4
Tests: TC-20…TC-26
Out of scope: …
```

**Bug**
```
Steps / Expected / Actual / Environment (prod, demo, local) / Screenshot
```

## 4. Working loop for one issue

1. Move the issue to *In Progress*, create a branch from an up-to-date `develop`: `<type>/<issue-number>-<short-name>`, e.g. `feature/167-account-details-redesign` (see [10 §1](10-devops.md#1-repository)).
2. Implement code + tests + doc changes, guided by the linked doc sections.
3. Run it locally (`.\mvnw verify`, Swagger or UI) and read the diff.
4. Open the PR into `develop`, move the card to *In Review*; CI runs.
5. Self-review with the checklist below; squash-merge into `develop`.
6. The PR description starts with `Closes #n`, so the issue closes on merge.

### One PR per user story (preferred)
- Preferably **one PR per user story and area**: e.g. all `US-06-BE-*` tasks in one PR in Sprint 2, `US-06-FE-*` in another PR in Sprint 3. The PR closes all its issues (`Closes #12, #13`).
- Foundation (`F-*`), `S-*` and `OPS-*` tasks get their own PR each.
- This is a guideline, not a hard rule: tiny related tasks may share a PR, a large story may be split into several PRs.
- Sprint 0 was a single cleanup PR.

### PR checklist
- [ ] Linked issue and requirement IDs
- [ ] Tests for new rules / endpoints; CI green
- [ ] No secrets, no `System.out`, no personal data in logs
- [ ] Docs updated (02 / 03 / 05 / ADR) if behaviour or contract changed
- [ ] UI texts in Ukrainian, checked on a narrow screen
- [ ] I understand every line

## 5. Cadence

| When | What | Time |
|---|---|---|
| Sprint start (every 2 weeks, Monday) | Pick issues for the sprint goal from [12](12-roadmap.md); split to ≤ 1 day | 30 min |
| During the sprint | Working loop; ~5–15 h/week | — |
| Sprint end (Sunday) | Release: PR `develop → master` (merge commit), tag `v0.N.0`, deploy ([10 §1](10-devops.md#branches)), 10-min demo to mom (from the sprint where UI exists), update roadmap with actual velocity | 1 h |
| After v1.0 | Monthly 15-min health check: backups exist, dependencies, open bugs | 15 min |

## 6. Communication with the school

- One contact person on the school side (the admin) — avoid collecting wishes from everybody in chats.
- Feature requests from the school go into the board as `story` with label `school-request` and are prioritised by Marko.
- Before any change visible to users, a short message in Ukrainian ("Що нового") is sent to the admin.
