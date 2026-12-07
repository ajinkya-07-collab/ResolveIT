# Development progress

## Phase 1 complete · Planning and environment setup

Created README.md, .gitignore, and three planning documents in a new ResolveIT directory. Initialized a local Git repository on main without a remote. Existing workspace files were preserved. No application code or database was created.

### Environment checks

| Check | Cloud workspace result |
|---|---|
| Directory and Git | Inspected with pwd, ls and git rev-parse. The parent workspace was not a valid Git checkout. |
| java --version | OpenJDK runtime 21.0.13 |
| javac --version | Compiler unavailable on PATH |
| mvn --version | Unavailable on PATH |
| node --version / npm --version | 24.22.3 / 11.19.1 |
| mysql --version / mysqld --version | Unavailable on PATH |
| git --version | 2.56.1 |
| eclipse --version | Unavailable on PATH |

These checks describe the cloud workspace. Use the PowerShell checks in the README to verify the separate Windows 11 installation. Build, application, and database tests are pending because this phase contains planning documents only.

### Manual review

Open README.md and render the Mermaid diagrams in ARCHITECTURE.md and DATABASE_DESIGN.md. Confirm the planned permissions, transitions, and Eclipse import steps. The Maven import becomes available after the next phase creates the POM.

### Interview questions

- **Why use a layered monolith?** A single deployable app keeps local setup simple. Controllers, services and repositories still have separate responsibilities and can be tested independently.
- **How will you prevent a user from accessing someone else's ticket?** Spring Security checks the user's role, then the ticket service verifies ownership or assignment for each resource access.
- **How will you prevent duplicate ticket references?** Use a database-generated ID in each reference and enforce a unique constraint.
- **Why use Flyway with Hibernate validation?** Flyway applies versioned schema changes. Hibernate checks that entity mappings match the resulting schema.

## Roadmap

| Phase | Scope and verification |
|---|---|
| 1 | Environment, architecture, ER diagram and Eclipse plan |
| 2 | Maven Wrapper, Java 21 Spring Boot skeleton, MySQL configuration and startup check |
| 3 | Entities, Flyway migrations and isolated MySQL validation |
| 4 | Registration, session login, logout, CSRF and authorization tests |
| 5 | Ticket workflow, comments and history with service tests |
| 6 | SLA, engineer suggestions, notifications, feedback, dashboards and CSV |
| 7 | Public pages and shared API client |
| 8 | Employee pages and end-to-end employee flow |
| 9 | Engineer pages and resolution flow |
| 10 | Administrator pages, category and user management, reports |
| 11 | Automated, end-to-end, access-control and responsive checks |
| 12 | Final README, API documentation, Postman collection, screenshots and interview guide |
| 13 | Publish the verified project to GitHub, deploy Spring Boot with MySQL over HTTPS, smoke-test public access, and record resume links |

The roadmap above was carried forward into implementation after the user authorized all local phases.

## Implementation and verification

Phases 2–12 were implemented in the Eclipse-importable Maven project after the user authorized working through the phases without approval checkpoints. The app includes public pages, all three workspaces, the support workflow, SLA and engineer assignment rules, history, feedback, notifications, user/category management, reports and CSV export.

- Built the static assets with `npm run build` and checked the browser JavaScript syntax with Node.
- Ran `./mvnw verify` with Java 21 on H2 in MySQL compatibility mode and on a separate MySQL 8.4.13 instance. Each run passed four tests, including the authenticated workflow integration test. Flyway emitted a MySQL version support warning. Both migrations applied successfully and Hibernate schema validation passed.
- Validated the local Compose configuration with `docker compose config -q`. Remote GitHub Actions and production deployment will be verified after their accounts are connected.
- Started the packaged application against MySQL with the development profile. A headless Chromium run passed all three role dashboards, employee submission, admin assignment, engineer resolution, employee closure and feedback. The engineer flow included a 390-pixel viewport and verified mobile navigation. The run caught a select-default issue, which was corrected before rerunning the workflow.

Phase 13 is prepared through GitHub Actions, a Dockerfile, Compose and the deployment guide. GitHub and the public host remain to be connected.

## PostgreSQL hosting update

Switched the runtime JDBC driver, Flyway module, schema, Compose service and GitHub Actions database to PostgreSQL. A clean Maven verification passed all four tests using H2 in PostgreSQL mode. The same four tests passed on a fresh PostgreSQL 17.12 instance, including Flyway migrations, Hibernate validation and the ticket workflow. Docker Compose configuration validation also passed.

Existing MySQL records require a separate data export and import. The free hosting guide now pairs the Render web service with a Neon PostgreSQL database. Hosted verification remains pending.
