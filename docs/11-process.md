# 11 — Process

Talk2Teach is built by one person with an AI pair-programmer. The process is deliberately light, but every change stays traceable: **issue → branch → PR → CI → merge → release**.

## 1. Roles

| Who | Does |
|---|---|
| **Marko** | Product owner and lead developer: decides priorities, reviews and **understands** every change, runs it locally, talks to the school, does releases and UAT |
| **AI pair-programmer (Claude)** | Writes most code and tests from the issue + docs, explains decisions, updates docs in the same PR |
| **Marko's mother (teacher)** | Domain expert: answers "how does it really work at school?", first test user |
| **School admin** | Acceptance of admin features, owner of production after handover |

> Portfolio rule: Marko must be able to explain every line in an interview. If generated code is unclear, ask for an explanation or a simpler version **before** merging.

## 2. Board

GitHub Projects board "Talk2Teach" with columns:

`Backlog` → `Ready` (refined, fits in ≤ 1 day) → `In progress` (max 2) → `Review` → `Done`

Fields: `Sprint`, `Size` (S ≤ 2 h, M ≤ 5 h, L ≤ 1 day — split anything bigger), `Area` (backend / frontend / devops / docs).
Labels: `story`, `bug`, `tech-debt`, `gap` (from [06 §6](06-backend-guide.md#6-gap-analysis-of-the-current-code)), `uat`, `pkg-nn`.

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

1. Move the issue to *In progress*, create branch `feature/<n>-<name>`.
2. Give the AI the issue + links to the relevant doc sections. It implements code + tests + doc changes.
3. Marko runs it locally (`docker compose up`, Swagger or UI), reads the diff, asks questions.
4. Open PR with the template; CI runs.
5. Self-review with the checklist below; squash-merge.
6. Close the issue (PR description: `Closes #n`).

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
| Sprint end (Sunday) | Tag release, deploy, 10-min demo to mom (from the sprint where UI exists), update roadmap with actual velocity | 1 h |
| After v1.0 | Monthly 15-min health check: backups exist, dependencies, open bugs | 15 min |

## 6. Communication with the school

- One contact person on the school side (the admin) — avoid collecting wishes from everybody in chats.
- Feature requests from the school go into the board as `story` with label `school-request` and are prioritised by Marko.
- Before any change visible to users, a short message in Ukrainian ("Що нового") is sent to the admin.
