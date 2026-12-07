# Architecture

The browser and API share a Spring Boot origin. Spring Security authenticates session requests, checks CSRF on mutations and enforces role access. Controllers parse and validate DTOs. Services enforce ownership and workflow rules and control transactions. Spring Data JPA repositories persist through Hibernate. Flyway owns schema changes and Hibernate validates the result.

```mermaid
flowchart LR
    UI["Browser · HTML, Tailwind, JavaScript, Chart.js"]
    SEC["Spring Security · session, CSRF, roles"]
    MVC["Spring MVC · controllers and DTOs"]
    SVC["Services · ownership, workflow and transactions"]
    REPO["Spring Data JPA · repositories"]
    DB[("PostgreSQL · resolveit_db")]
    FLY["Flyway · versioned migrations"]
    AOP["Spring AOP · operational logging"]
    UI -->|Same-origin Fetch and JSON| SEC --> MVC --> SVC --> REPO --> DB
    FLY --> DB
    AOP -.-> SVC
```

## Roles

| Role | Ticket access | Allowed actions |
|---|---|---|
| Employee | Tickets they created | Register, create tickets, comment, view activity, confirm resolution, reopen with a reason, rate a closed ticket once |
| Engineer | Tickets currently assigned to them | Comment, start work, request information, place work on hold, resume and resolve with notes |
| Administrator | All tickets | Assign and reassign, change priority, manage users and categories, review feedback and analytics, export CSV |

Each role has a dashboard, profile, password change and in-app notifications. Administrator and engineer accounts are provisioned outside public registration. Administrators cannot deactivate their own account. Reassigning a ticket removes the previous engineer's access. Deactivation must also block existing sessions.

## Lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN: Employee creates
    OPEN --> ASSIGNED: Admin assigns
    ASSIGNED --> IN_PROGRESS: Assigned engineer starts
    IN_PROGRESS --> ON_HOLD: Assigned engineer pauses
    ON_HOLD --> IN_PROGRESS: Assigned engineer resumes
    IN_PROGRESS --> RESOLVED: Assigned engineer supplies notes
    RESOLVED --> CLOSED: Ticket owner confirms
    RESOLVED --> REOPENED: Ticket owner gives reason
    REOPENED --> ASSIGNED: Admin assigns
    REOPENED --> IN_PROGRESS: Existing assignee resumes
```

Proposed details for approval. Reassignment is available for active tickets and preserves the current state except for OPEN and REOPENED, which move to ASSIGNED. The resolution deadline is calculated from creation at 4, 8, 24 or 48 elapsed hours for critical, high, medium or low priority. For an active ticket, a priority change recalculates the deadline from the original creation time. Holding or reopening does not reset it. Once reopened, the current resolution timestamp is cleared and prior resolution events remain in the timeline. Mark unresolved tickets approaching deadline within the final 25% of their SLA window.

Suggest active, available engineers. Rank matching specializations first, then fewer active assignments, then user ID for a stable tie-break. The administrator confirms assignments. Ticket changes, their activity records and resulting in-app notifications are persisted together.

## Proposed source layout

```text
ResolveIT/
  pom.xml
  mvnw
  mvnw.cmd
  .mvn/wrapper/
  src/main/java/com/resolveit/
    ResolveItApplication.java
    config/ controller/ service/ repository/ entity/
    dto/request/ dto/response/ enums/ exception/ security/ aspect/ mapper/
  src/main/resources/
    application.properties
    db/migration/
    static/
      index.html  login.html  register.html
      employee/ engineer/ admin/ css/ js/ assets/
  src/test/java/com/resolveit/
  src/test/resources/
  docs/
  postman/
```

Constructor injection keeps dependencies explicit. AOP logs service operation names and outcomes without credentials or ticket contents. Activity records answer who changed a ticket and when. Those records belong to business logic and are stored in the database.
