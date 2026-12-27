# Lectern, a learning marketplace

Instructors publish short courses; students enrol, pay and keep their place lesson by lesson. Spring Boot services behind Spring Cloud Gateway, with an Angular front end and Keycloak sign-in.

![Course list](docs/screenshots/courses.png)

| Enrolling | Studying |
| --- | --- |
| ![Enrolment with a test card](docs/screenshots/enrol.png) | ![Lessons with progress](docs/screenshots/lessons.png) |

Finishing every lesson earns a certificate with a public link, so an employer can check it without an account.
The page shows the name, the course and the date, and nothing else about the student.

![A certificate as anyone with the link sees it](docs/screenshots/certificate.png)

## Run it

```bash
docker compose up -d --build
```

The first build takes a few minutes. Then open <http://localhost:4800> and pick the **Student** (`sara`) or **Instructor** (`tarek`) demo account, password `Demo-pass-2026`.

These accounts and the secrets in the repository are for local use only.

## How it fits together

```mermaid
flowchart LR
  B[Angular] -->|/api| G[Gateway]
  B -.sign in.-> K[Keycloak]
  G --> C[Catalog]
  G --> E[Enrolment]
  G --> P[Payment]
  E -->|course and price| C
  E -->|charge| P
  C --- DC[(MariaDB)]
  E --- DE[(PostgreSQL)]
  P --- DP[(SQL Server)]
```

Each service owns its database and checks the token itself. Services call each other with their own client credentials, on `/internal` paths that the gateway does not route.

## Three database engines

| Service | Engine | What the schema relies on |
| --- | --- | --- |
| Catalog | MariaDB 11.8 | Foreign key with cascade, check constraint on the price, `utf8mb4` for any language |
| Enrolment | PostgreSQL 17 | Unique (student, course), so nobody is enrolled twice |
| Payment | SQL Server 2022 | Filtered unique index: one charge per purchase may be pending or succeeded |

Each service carries its own driver and Flyway migrations, and its tests run against the real engine in Testcontainers.

## Rules it keeps

| Rule | How |
| --- | --- |
| Nobody pays twice for a course | The charge is keyed on the enrolment, and a unique index allows one live charge per key |
| The price cannot be changed from the browser | The enrolment service reads it from the catalog |
| Lesson text is for enrolled students | Public endpoints return titles only |
| Only the owner edits a course | Someone else's course is reported as not found |

## Payments are a stand-in

No money moves and no card details are asked for. A test token chooses whether the charge succeeds, so the project runs without an account at any payment provider.

## Stack

Java 17, Spring Boot 4.2, Spring Security, Spring Data JPA, Spring Cloud Gateway, PostgreSQL, MariaDB, SQL Server, Flyway, Gradle, Angular 22, Angular Material, RxJS, Keycloak, Docker Compose, Testcontainers, Playwright, GitHub Actions.

## Tests

```bash
./gradlew test               # needs Docker: each service tests against its own engine
cd e2e && npm ci && npm test # needs a freshly started Compose stack
```

## Known limits

- The gateway addresses services by name; there is no service registry.
- A crash between creating a charge and recording its result leaves it pending, and nothing settles it automatically.
- Courses cannot be edited or removed after creation, only extended with lessons.
- Keycloak runs in development mode.
- The demo signs in to SQL Server as `sa`; a real deployment would use a login limited to that database.
- SQL Server is the Developer edition image, licensed for development and testing only.
