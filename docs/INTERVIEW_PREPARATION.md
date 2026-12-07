# Interview preparation

ResolveIT solves a common support problem by keeping ticket assignment, updates, SLA tracking and feedback together. The project demonstrates domain rules and security through a workflow that can be explained from submission through confirmation.

| Question | Answer |
|---|---|
| Why Spring Boot? | Boot configures Spring MVC, security and data access from the dependencies and application properties. It packages the app and embedded server as a runnable JAR. |
| How do DI and IoC work? | Spring discovers annotated components below the application package and builds their dependencies. For example, it injects repositories into TicketService through its constructor. |
| Where are beans declared? | Controllers, services and the aspect are component-scanned. SecurityConfig explicitly declares the filter chain, BCrypt encoder and session registry using Bean methods. |
| How does a request reach PostgreSQL? | The security filters run first. Spring MVC matches the route, binds query parameters or maps JSON into a request record, and runs validation. The controller calls a service. The service calls Spring Data JPA, where Hibernate maps entity changes to SQL. |
| How are REST responses built? | Services use response DTOs to expose selected fields without serializing JPA relationships or passwords. The browser uses Fetch and inserts response text through DOM text APIs. |
| What triggers AOP? | TicketLogging has before, after-returning and after-throwing advice for workflow methods. It logs operation names and outcomes. Durable history records are saved by the ticket service with the business change. |
| What are the important JPA relationships? | Many tickets belong to an employee or category. The engineer is optional until assignment. A unique foreign key limits feedback to one row per ticket. |
| How do authentication and authorization differ? | The login filter authenticates against stored BCrypt hashes and creates a session. Route access checks roles and the ticket service independently checks the employee or assigned engineer for resource access. |
| Why use CSRF with sessions? | Cookies are sent automatically by browsers. A CSRF token requires the client to prove it received a value from this origin before accepting state changes. |
| Where are status rules enforced? | TicketService validates the role, resource ownership and allowed transition. Closing and reopening require RESOLVED and resolution requires an engineer and notes. |
| Why use transactions? | Ticket changes, activity writes and notifications are committed as a unit. A ticket version detects competing writes, and the feedback unique index arbitrates duplicate submissions. |
| How are errors handled? | Bean Validation rejects malformed requests. ApiErrors maps domain and persistence failures into HTTP statuses and JSON messages. The frontend renders errors without exposing stack traces. |
| How is the project tested? | Unit tests exercise SLA timing and transitions. MockMvc tests exercise session authentication, authorization, CSRF, validation and persistence together. CI is configured to run against a fresh PostgreSQL service container. |
