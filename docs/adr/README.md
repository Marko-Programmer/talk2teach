# Architecture Decision Records

Why things are the way they are. Format: [template.md](template.md). Process: [ADR-0001](0001-record-architecture-decisions.md).

| ADR | Title | Status |
|---|---|---|
| [ADR-0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [ADR-0002](0002-layered-monolith.md) | Layered monolith: one Spring Boot API + one Angular SPA | Accepted |
| [ADR-0003](0003-technology-stack.md) | Technology stack | Accepted |
| [ADR-0004](0004-email-as-login.md) | E-mail is the login identifier | Accepted |
| [ADR-0005](0005-account-provisioning.md) | Parents self-register, staff accounts are created by admins | Accepted |
| [ADR-0006](0006-stateless-jwt.md) | Stateless JWT authentication with BCrypt | Accepted |
| [ADR-0007](0007-slot-status-and-locking.md) | Slot status enum + optimistic locking + partial unique index | Accepted |
| [ADR-0008](0008-slot-generation-from-range.md) | Teachers generate slots from a time range | Accepted |
| [ADR-0009](0009-school-local-time.md) | Store and exchange school-local time | Accepted |
| [ADR-0010](0010-deactivation-instead-of-delete.md) | Deactivate users instead of deleting them | Accepted |
| [ADR-0011](0011-flyway-migrations.md) | Flyway owns the database schema | Accepted |
| [ADR-0012](0012-free-hosting.md) | Free hosting: Cloudflare Pages + Render + Neon | Accepted |
| [ADR-0013](0013-ui-language.md) | Ukrainian UI, English code and docs | Accepted |
| [ADR-0014](0014-reuse-old-frontend.md) | Reuse screens from the old prototype | Accepted |
