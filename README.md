# MandateIQ

[![CI](https://github.com/Moustafa-Ameen/mandateiq/actions/workflows/ci.yml/badge.svg)](https://github.com/Moustafa-Ameen/mandateiq/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)

MandateIQ is a Spring Boot wealth-management platform for advisor-led suitability checks, portfolio drift monitoring, transaction review, and rebalancing recommendations.

This is my strongest backend portfolio project: it shows realistic domain modeling, secured REST APIs, PostgreSQL persistence, schema migrations, automated tests, CI, API documentation, Docker deployment, and a built-in advisor dashboard.

## Screenshots

![Portfolio overview with risk score, portfolio value, drift status and current exposure](docs/screenshots/overview.png)

The mandate target editor checks each proposed mix against the client's risk category as you type, using the same suitability rules the API enforces on save:

![Target allocation editor showing live suitability warnings](docs/screenshots/target-editor.png)

Suitability-aware rebalancing tickets and the immutable transaction ledger, where entries are corrected by reversal rather than edited:

![Rebalancing recommendations and transaction ledger](docs/screenshots/trades.png)

The activity feed reads the audit log, for one client or the whole book:

![Activity feed built from the audit log](docs/screenshots/activity.png)

## Run the Demo

There is no public deployment right now. Run it locally with `docker compose up --build`, then open the dashboard at `http://localhost:8080/dashboard/`. See [Setup](#setup) for details.

> Demo note: MandateIQ is a portfolio project built for mock advisor/client workflows. Do not enter real client, financial, or personal data.

## Recruiter Snapshot

| Area | Evidence |
| --- | --- |
| Backend depth | Java 21, Spring Boot 3.3, REST controllers, service layer, DTOs, validation, exception handling |
| Security | JWT authentication, Spring Security, advisor ownership checks, protected endpoints |
| Data | PostgreSQL, Flyway migrations, seeded demo data, JPA entities/repositories |
| Domain logic | risk scoring, allocation suitability, portfolio drift, rebalancing recommendations, immutable ledger |
| Quality | GitHub Actions CI, Maven verify, unit tests, security tests, Flyway/Postgres integration test |
| Deployment | Dockerfile, Docker Compose, Railway deployment guide, Swagger docs, built-in dashboard |

## What It Does

MandateIQ models a simplified advisor workflow:

1. Register or log in as an advisor.
2. Create a client profile and questionnaire-based risk category.
3. Define a target allocation across six asset classes.
4. Add holdings and calculate current exposure.
5. Run a target-vs-current portfolio drift report.
6. Generate suitability-aware rebalance recommendations.
7. Record and reverse transactions through an immutable ledger.
8. Audit important advisor actions.

## Core Features

- JWT advisor authentication with register/login endpoints
- Client CRUD with questionnaire-based risk scoring
- Risk categories: `CONSERVATIVE`, `BALANCED`, `GROWTH`, `AGGRESSIVE`
- Target allocation management across six asset classes, with an interactive editor and model portfolios per risk category
- Dry-run suitability check (`POST /target-allocation/check`) for live feedback before saving
- Allocation total validation and suitability checks by client risk category
- Holdings capture with current portfolio value and allocation percentages
- Immutable transaction ledger with reversal transactions; each entry can be reversed once, and reversals cannot be reversed (enforced in the database)
- Portfolio drift reports with configurable threshold, defaulting to `5%`
- Rebalancing recommendations with suitability warnings
- Audit logs for important advisor actions, with an activity feed (`GET /api/v1/audit-logs`) filterable by client and by whether to include report views
- Book summary header (`GET /api/v1/advisor/summary`): AUM, client count, clients outside the drift band, unsuitable or missing targets, and last activity
- Built-in animated advisor dashboard served by Spring Boot
- Flyway-managed PostgreSQL schema and seed data
- Swagger/OpenAPI documentation
- Dockerfile, Docker Compose, and GitHub Actions CI

## Architecture

```mermaid
graph TD
    A[Advisor Dashboard] --> B[Spring MVC Controllers]
    B --> C[Application Services]
    C --> D[Domain Rules]
    D --> E[JPA Repositories]
    E --> F[(PostgreSQL)]
    C --> G[Audit Log]
    B --> H[Swagger / OpenAPI]
    I[JWT Filter] --> B
    J[Flyway Migrations] --> F
```

The code is organized by business capability:

- `auth`: advisor accounts, login, JWT, Spring Security
- `clients`: client profiles and ownership checks
- `risk`: questionnaire scoring and risk-category mapping
- `allocation`: target allocations and suitability validation
- `holdings`: portfolio holdings and current allocation calculations
- `transactions`: immutable ledger and reversal entries
- `drift`: target-vs-current drift reports
- `recommendations`: rebalancing suggestions and warnings
- `audit`: action logging
- `common`: shared enums, errors, exception handling, dashboard routing

Controllers stay thin, entities stay behind DTOs, and business behavior is concentrated in services.

## Tech Stack

- Java 21
- Spring Boot 3.3.5
- Spring Web, Spring Data JPA, Spring Security, Spring Validation
- PostgreSQL
- Flyway
- JWT via JJWT
- OpenAPI via springdoc
- Maven
- JUnit 5, Mockito, Spring Security Test, Testcontainers
- Docker, Docker Compose
- GitHub Actions

## API Documentation

Local development:

- Dashboard: `http://localhost:8080/dashboard/`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Dashboard Workflow

The dashboard is served by Spring Boot, so it does not require a separate frontend server.

Open:

```text
http://localhost:8080/dashboard/
```

From there you can:

- Register or log in as an advisor
- Build a demo mandate in one click
- Watch exposure, drift, and recommendation views update from live API data
- Review client risk profile and mandate details
- Edit the target allocation with sliders, start from a model portfolio for the client's risk category, and see suitability warnings before saving
- View a donut chart of current exposure
- Compare target allocation against live holdings
- Run a drift report with threshold status
- Review buy/sell rebalance tickets
- Record and view ledger entries, and reverse an entry with a reason
- Browse the activity feed for the selected client or the whole book

## Setup

Prerequisites:

- Java 21
- Maven 3.9+
- Docker Desktop, if using Docker Compose or Testcontainers

Create a local `.env` from `.env.example` if running outside Compose.

Run PostgreSQL and the API:

```bash
docker compose up --build
```

Or run PostgreSQL only and start the app locally:

```bash
docker compose up postgres
mvn spring-boot:run
```

Seed data is included:

- Advisor email: `advisor@example.com`
- Advisor password: `password`
- Sample client: `22222222-2222-2222-2222-222222222222`

## Example API Flow

Register an advisor:

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "name": "Maya Advisor",
  "email": "maya@example.com",
  "password": "Password123!"
}
```

Create a client:

```http
POST /api/v1/clients
Authorization: Bearer <token>
Content-Type: application/json

{
  "name": "Omar Hassan",
  "email": "omar@example.com",
  "country": "United Arab Emirates",
  "age": 39,
  "investmentHorizon": "LONG",
  "liquidityNeeds": "MEDIUM",
  "incomeStability": "HIGH",
  "riskTolerance": "HIGH",
  "investmentObjective": "CAPITAL_GROWTH"
}
```

Set target allocation:

```http
PUT /api/v1/clients/{clientId}/target-allocation
Authorization: Bearer <token>
Content-Type: application/json

{
  "allocations": [
    { "assetClass": "GLOBAL_EQUITY", "percentage": 45 },
    { "assetClass": "GCC_EQUITY", "percentage": 15 },
    { "assetClass": "BONDS", "percentage": 20 },
    { "assetClass": "CASH", "percentage": 10 },
    { "assetClass": "ALTERNATIVES", "percentage": 5 },
    { "assetClass": "REAL_ESTATE", "percentage": 5 }
  ]
}
```

Generate drift report:

```http
GET /api/v1/clients/{clientId}/drift?threshold=5
Authorization: Bearer <token>
```

Generate recommendations:

```http
GET /api/v1/clients/{clientId}/recommendations/rebalance
Authorization: Bearer <token>
```

## Testing and CI

Run the test suite:

```bash
mvn test
```

Run the full build:

```bash
mvn verify
```

CI runs `mvn --batch-mode verify` on pushes and pull requests to `main`.

Current coverage areas include:

- risk scoring
- target allocation totals
- allocation suitability
- transaction immutability
- drift calculation
- rebalancing warnings
- protected endpoint access
- Flyway/PostgreSQL integration behavior

## Future Improvements

- Add market price ingestion and automatic holding valuation
- Add multi-currency FX conversion
- Expand PostgreSQL/Flyway integration coverage through Testcontainers
- Add pagination and filtering for large ledgers
- Add role-based team permissions for advisor firms
- Add generated API examples directly in OpenAPI annotations

## Author

Built by [Moustafa Ameen](https://github.com/Moustafa-Ameen).
