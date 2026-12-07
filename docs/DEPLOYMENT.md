# GitHub publication and deployment

## Publish the source

Create an empty GitHub repository under your account and choose visibility. From the project directory in PowerShell, connect the remote after reviewing the files and local commit.

```powershell
git status
git log -1 --oneline
git remote add origin https://github.com/<owner>/<repository>.git
git push -u origin main
```

The Verify ResolveIT workflow builds frontend assets and runs the Maven suite on a dedicated MySQL 8.4 service. Keep local environment configuration and passwords outside Git.

## Host the app

Choose a host that accepts a GitHub repository or Dockerfile and provides a persistent MySQL 8 database, either directly or through a separate managed MySQL service. Check current costs and provider terms before provisioning. The Dockerfile builds the Java JAR using Maven Wrapper and copies it to a Java 21 runtime image.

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

## Card-free hosting candidate

The Render Blueprint in `render.yaml` selects a **Free** Docker web service. It accepts the existing MySQL JDBC configuration through environment variables. Render may spin down an idle free service.

For a card-free database, TiDB Cloud Starter in MySQL-compatible mode is a candidate. Choose a cluster with the free quota and leave consumption-based billing disabled. Create an empty schema. Use the JDBC connection details from the database provider and enable TLS with server identity verification. Confirm that the Render service can connect, Flyway applies both migrations, Hibernate validates the schema, and a ticket created through the public interface survives an application restart. TiDB Cloud compatibility remains to be verified against a provisioned cluster.

Enter the database and administrator credentials directly in Render's environment settings. Keep any provider-issued CA certificates and passwords out of the repository. Stop if either dashboard requires a paid plan.
