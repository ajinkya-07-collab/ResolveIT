# Database design

The PostgreSQL database is `resolveit_db`. Flyway creates and evolves the schema. Use PostgreSQL integration tests with a dedicated test database.

```mermaid
erDiagram
    USERS ||--o{ TICKETS : creates
    USERS o|--o{ TICKETS : assigned_to
    CATEGORIES ||--o{ TICKETS : classifies
    TICKETS ||--o{ TICKET_COMMENTS : contains
    USERS ||--o{ TICKET_COMMENTS : writes
    TICKETS ||--o{ TICKET_ACTIVITY : records
    USERS ||--o{ TICKET_ACTIVITY : performs
    TICKETS ||--o| FEEDBACK : receives
    USERS ||--o{ FEEDBACK : submits
    USERS ||--o{ NOTIFICATIONS : receives
    TICKETS ||--o{ NOTIFICATIONS : triggers
    USERS {
        bigint id PK
        string email UK
        string password_hash
        string role
        boolean active
        boolean available
    }
    CATEGORIES {
        bigint id PK
        string name UK
        boolean active
    }
    TICKETS {
        bigint id PK
        string ticket_number UK
        bigint category_id FK
        bigint employee_id FK
        bigint engineer_id FK
        string priority
        string status
        datetime sla_deadline
        int version
    }
    TICKET_COMMENTS {
        bigint id PK
        bigint ticket_id FK
        bigint user_id FK
    }
    TICKET_ACTIVITY {
        bigint id PK
        bigint ticket_id FK
        bigint performed_by FK
        string action
    }
    FEEDBACK {
        bigint id PK
        bigint ticket_id FK, UK
        bigint employee_id FK
        int rating
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        bigint ticket_id FK
        boolean is_read
    }
```

The diagram shows keys and selected fields. The migrations include the remaining attributes and timestamps from the specification.

- Normalize email and enforce uniqueness in PostgreSQL. Use foreign keys and retain historical rows through deactivation.
- Format the public reference from the database-generated ID and UTC creation year inside the creation transaction. The unique reference index backs searches and prevents duplicates. Allow the column to be temporarily null during the insert that obtains the ID. Roll back the transaction if assigning the reference fails.
- Add an optimistic locking version to tickets to reject competing writes and return a conflict the client can recover from by refreshing. Enforce one feedback row per ticket with a unique constraint and constrain ratings to 1–5.
- Preserve the category foreign key and store its name at ticket creation as a historical snapshot. The snapshot keeps the label visible even when an administrator renames or deactivates the category.
- Keep timestamps in UTC and display them in the user's local time. Index ticket status, employee, engineer and creation date. Add history and notification indexes to support per-ticket timelines and per-user inboxes.
- Seed the nine standard categories through a migration. Create demo accounts, tickets, comments, activity and feedback only through an explicitly selected development profile with credentials supplied through environment variables.
