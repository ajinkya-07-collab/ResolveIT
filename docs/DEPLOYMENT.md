# GitHub publication and deployment

## Publish the source

Create an empty GitHub repository under your account and choose visibility. From the project directory in PowerShell, connect the remote after reviewing the files and local commit.

```powershell
git status
git log -1 --oneline
git remote add origin https://github.com/<owner>/<repository>.git
git push -u origin main
```

The Verify ResolveIT workflow builds frontend assets and runs the Maven suite on a dedicated PostgreSQL 17 service. Keep local environment configuration and passwords outside Git.

## Host the app

Choose a host that accepts a GitHub repository or Dockerfile and provides a persistent PostgreSQL database, either directly or through a separate managed PostgreSQL service. Check current costs and provider terms before provisioning. The Dockerfile builds the Java JAR using Maven Wrapper and copies it to a Java 21 runtime image.

Configure these values through the host's environment settings.

| Variable | Value |
|---|---|
| DB_URL | JDBC URL for the production schema with provider-recommended TLS settings |
| DB_USERNAME and DB_PASSWORD | Credentials for the app's schema |
| ADMIN_EMAIL and ADMIN_PASSWORD | Initial administrator credentials |
| PORT | Hosting platform's assigned HTTP port |
| SECURE_COOKIES | true when the public endpoint uses HTTPS |

Provision the database before starting the app. Flyway runs at startup before Hibernate validates the schema. Use the production defaults without the demo profile. The included Compose file is a local rehearsal. Run it with the same DB_PASSWORD, ADMIN_EMAIL and ADMIN_PASSWORD set in PowerShell using `docker compose up --build`.

## Verify and add to the resume

Open the deployed HTTPS URL in a signed-out browser. Confirm registration and login from a new session. With separate employee, engineer and admin accounts, submit, assign, resolve and close a sample ticket. Verify restricted data returns an access error to unrelated accounts. Add the actual GitHub and HTTPS links to the README when those checks pass.

**ResolveIT — IT Helpdesk & Ticket Management System | GitHub | Live Demo**

## Free deployment with Render and Neon

The Blueprint in `render.yaml` deploys a **Free** Docker web service. Render may spin down the app when idle. The first request after a period of inactivity can take longer.

1. Sign in to [Neon](https://console.neon.tech/) and create a project on its **Free** plan. Create a database named `resolveit_db` or use the default database. Copy the connection details for the **direct**, non-pooled host.
2. In [Render](https://dashboard.render.com/), choose **New → Blueprint**, connect the ResolveIT GitHub repository and select the `main` branch. Confirm that the Blueprint selects a Free web service.
3. Set `DB_URL` to `jdbc:postgresql://<neon-direct-host>:5432/<database>?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory`. Enter the Neon role and password separately as `DB_USERNAME` and `DB_PASSWORD`. Set the initial `ADMIN_EMAIL` and `ADMIN_PASSWORD` directly in Render.
4. Deploy and wait for Flyway migration and application startup in the Render logs. Test registration, sign-in and the ticket workflow at the issued HTTPS URL. Add that URL to the README after verification.

Choose Free plans and keep credentials out of GitHub and chat. No local Eclipse or PostgreSQL setup is needed for this deployment.
