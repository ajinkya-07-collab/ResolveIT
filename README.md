# ResolveIT

**Simplify Support. Resolve Faster.**

ResolveIT is an IT helpdesk application. Employees submit and track IT issues, administrators assign work and monitor service levels, and engineers investigate and resolve assigned tickets. The project demonstrates Java full-stack development through a complete support workflow.

The app includes role dashboards, ticket assignment, SLA tracking, comments, activity history, notifications, feedback and CSV reporting.

## Technology stack

| Layer | Plan |
|---|---|
| Java and IDE | JDK 21, Eclipse IDE for Enterprise Java and Web Developers with Maven integration (m2e) |
| Build | Maven Wrapper with Maven 3.9.11 |
| Backend | Spring Boot 3.5.16 with Spring MVC, Security, Data JPA, Hibernate, Validation and AOP |
| Database | MySQL 8.4 LTS, Connector/J and Flyway with MySQL support |
| Frontend | HTML5, Tailwind CSS 4, vanilla JavaScript ES6+, Fetch, JSON, Lucide, Chart.js 4 |
| Frontend build | Node.js 24 LTS and npm. Bundle or vendor the browser assets locally. |
| Testing | JUnit 5, Mockito, Spring Security Test, MockMvc, isolated MySQL integration tests and Postman |
| Version control | Git locally. GitHub publication requires explicit approval. |

Spring Boot manages compatible backend dependency versions. Pin frontend dependency versions in the npm lockfile once frontend implementation begins. Compile Tailwind CSS into Spring Boot's static assets so Eclipse can launch the app without a frontend development server.

## Windows 11 setup for Eclipse

Install JDK 21, Eclipse with m2e, MySQL Server 8.4 and Git. Node.js and npm are needed for frontend asset development. A global Maven installation is optional because the project will include `mvnw.cmd`.

Check your Windows installation in PowerShell.

```powershell
java -version
javac -version
git --version
mysql --version
node --version
npm.cmd --version
```

MySQL may be installed as a Windows service even if its CLI is missing from PATH. Check Eclipse under **Window → Preferences → Java → Installed JREs** and select a JDK 21 installation.

Extract or clone the project, then use **File → Import → Maven → Existing Maven Projects** and select the `ResolveIT` folder. Eclipse generates its project metadata on import. Open `ResolveItApplication.java` and select **Run As → Java Application**. If Spring Tools is installed, **Run As → Spring Boot App** is also available.

Set required environment variables under **Run → Run Configurations → Environment** for Eclipse launches. For PowerShell launches, set them in the same session that runs the wrapper. Configuration names are `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_EMAIL` and `ADMIN_PASSWORD`. The database name is `resolveit_db`.

Create the development database through MySQL Workbench or the MySQL client. Run these statements as a local MySQL administrator and substitute your own password.

```sql
CREATE DATABASE resolveit_db CHARACTER SET utf8mb4;
CREATE USER 'resolveit'@'localhost' IDENTIFIED BY '<your-local-database-password>';
GRANT ALL PRIVILEGES ON resolveit_db.* TO 'resolveit'@'localhost';
```

Use these environment values in the Eclipse run configuration or PowerShell. The initializer creates one administrator on first start with the supplied email and password. Once the account exists, manage its password from the app.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/resolveit_db'
$env:DB_USERNAME = 'resolveit'
$env:DB_PASSWORD = '<your-local-database-password>'
$env:ADMIN_EMAIL = '<your-admin-email>'
$env:ADMIN_PASSWORD = '<your-admin-password>'
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Open http://localhost:8080. Use the supplied admin email to sign in or register a separate employee account. Set `SPRING_PROFILES_ACTIVE=demo` and `DEMO_PASSWORD` before starting with a fresh database to seed three engineers and five employees. Sign in with `engineer1@demo.resolveit.example` through `engineer3@demo.resolveit.example` or `employee1@demo.resolveit.example` through `employee5@demo.resolveit.example` using your demo password. Disable the demo profile after seeding.

Frontend assets are committed, so Eclipse can launch without Node. For styling or vendor changes use `npm.cmd ci` followed by `npm.cmd run build` and commit the regenerated assets.

## Testing

`.\mvnw.cmd verify` runs unit tests and a workflow integration test against an isolated H2 database. To exercise MySQL, provision an empty dedicated database called `resolveit_test` and set `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` before running the same command. Use a fresh test database on repeat runs. Never point integration tests at application data.

## Project layout

- `src/main/java/com/resolveit` contains security, controllers, workflow services, entities and repositories.
- `src/main/resources/db/migration` contains Flyway SQL.
- `src/main/resources/static` contains the public pages and role workspaces.
- `src/test` contains unit and authenticated workflow tests.
- `postman` contains the local API collection.

## Project documentation

- [Architecture, roles and workflow](docs/ARCHITECTURE.md)
- [Schema and ER diagram](docs/DATABASE_DESIGN.md)
- [Development progress](docs/DEVELOPMENT_PROGRESS.md)
- [REST API and Postman](docs/API_DOCUMENTATION.md)
- [Interview preparation](docs/INTERVIEW_PREPARATION.md)
- [GitHub publication and deployment](docs/DEPLOYMENT.md)

## GitHub and public demo

After the final verification phase, publish the complete source and documentation to GitHub and deploy the Spring Boot application with a supported MySQL instance. Prefer a no-cost host if a suitable option is available at deployment time. Confirm any cost before provisioning paid resources.

Set production database and administrator credentials on the host, apply Flyway on startup, and use HTTPS with secure session cookies. Any public demo access will use limited-permission accounts and sample data. Add the GitHub and live HTTPS URLs to the README and verify the website from a signed-out session before using the links on a resume.

Resume format after deployment: **ResolveIT — IT Helpdesk & Ticket Management System | GitHub | Live Demo**

## Screenshots and future enhancements

Screenshots captured against the demo database are available for the [home page](docs/screenshots/home.png), [administrator dashboard](docs/screenshots/admin.png), and [mobile engineer ticket view](docs/screenshots/engineer-mobile.png).

Future enhancements include attachments, SLA policies by team, and automated cross-browser coverage.
