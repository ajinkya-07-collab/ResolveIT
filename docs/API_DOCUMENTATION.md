# API documentation

The API is same-origin and uses a session cookie. Before each session's first mutation, fetch `GET /api/auth/csrf` and send the returned token using its `headerName`. On login or logout the token changes. Login takes form fields `email` and `password`. Other mutations accept JSON. A missing or stale CSRF token returns 403. Secure cookies require HTTPS when enabled.

| Resource | Methods and routes |
|---|---|
| Auth | POST /api/auth/register, POST /api/auth/login, POST /api/auth/logout, GET /api/auth/me, GET /api/auth/csrf |
| Tickets | POST /api/tickets, GET /api/tickets/my, GET /api/tickets/assigned, GET /api/tickets/{id} |
| Workflow | PATCH /api/tickets/{id}/status, PATCH /api/tickets/{id}/close, PATCH /api/tickets/{id}/reopen |
| History | GET and POST /api/tickets/{id}/comments, GET /api/tickets/{id}/activity |
| Feedback | GET and POST /api/tickets/{id}/feedback, GET /api/admin/feedback |
| Admin tickets | GET /api/admin/tickets, PATCH /api/admin/tickets/{id}/assign, PATCH /api/admin/tickets/{id}/priority, GET /api/admin/tickets/{id}/suggested-engineer |
| User management | GET /api/admin/users, POST /api/admin/engineers, PUT /api/admin/engineers/{id}, PATCH /api/admin/users/{id}/status |
| Categories | GET /api/categories, GET and POST /api/admin/categories, PUT /api/admin/categories/{id}, PATCH /api/admin/categories/{id}/status |
| Analytics | GET /api/dashboard/{employee,engineer,admin}, GET /api/admin/reports, GET /api/admin/reports/export |
| Profile | GET and PUT /api/profile, PATCH /api/profile/password |
| Notifications | GET /api/notifications, PATCH /api/notifications/{id}/read, PATCH /api/notifications/read-all |

Ticket lists support zero-based `page`, `size` up to 100, `search`, `status`, `priority`, `categoryId` and `sort` with newest, oldest or deadline. User lists accept `role`, `search`, `page` and `size`. Paged responses contain `content` and a `page` metadata object.

Create tickets with `title`, `description`, numeric `categoryId` and `priority`. Workflow status changes use `status` and optional `notes`, required for RESOLVED. Comments and reopen use `text`. Assignment uses `engineerId`. Feedback uses numeric `rating` and optional `message`. Category and account activation use Boolean `active`.

Expected codes include 200 for reads/updates, 201 for creates, 204 for successful empty responses, 400 for invalid input or transitions, 401 for unauthenticated API access, 403 for inaccessible resources, 404 for missing resources and 409 for conflicts. Validation errors return a JSON `message`.

Import the collection in `postman/`. Set `baseUrl` and local Postman variables `email` and `password`. Execute Get CSRF, Sign in, and Get CSRF again for the authenticated token. Switch users by signing out and starting the sequence again.
