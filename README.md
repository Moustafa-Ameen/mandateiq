# MandateIQ

MandateIQ is a Spring Boot wealth-management platform for advisor-led suitability checks, portfolio drift monitoring, transaction review, and rebalancing recommendations.

**Live Demo:** [https://mandateiq-production.up.railway.app/dashboard/](https://mandateiq-production.up.railway.app/dashboard/)

**API Docs:** [https://mandateiq-production.up.railway.app/swagger-ui.html](https://mandateiq-production.up.railway.app/swagger-ui.html)

> Demo note: MandateIQ is a portfolio project built for mock advisor/client workflows. Do not enter real client or financial data.

## Why This Project Exists

This project is designed as a portfolio-quality full-stack backend sample: realistic enough to show domain modeling, validation, security, persistence, auditability, automated tests, and a polished advisor dashboard without becoming over-engineered.

## Features

- JWT advisor authentication with register/login endpoints
- Client CRUD with questionnaire-based risk scoring
- Risk categories: `CONSERVATIVE`, `BALANCED`, `GROWTH`, `AGGRESSIVE`
- Target allocation management across six asset classes
- Allocation total validation and suitability rules by client risk category
- Holdings capture with current portfolio value and allocation percentages
- Immutable transaction ledger with reversal transactions
- Portfolio drift reports using a configurable threshold, defaulting to `5%`
- Rebalancing recommendations with suitability warnings
- Audit logs for important advisor actions
- Animated MandateIQ advisor dashboard for the main portfolio workflow
- Flyway-managed PostgreSQL schema and seed data
- Swagger/OpenAPI documentation
- JUnit 5 tests with Testcontainers dependencies ready for integration tests
- Dockerfile, Docker Compose, and GitHub Actions CI

## Architecture Overview

The code is organized by business capability:

- `auth`: advisor accounts, login, JWT, Spring Security
- `clients`: client profiles and ownership checks
- `risk`: questionnaire scoring and risk-category mapping
- `allocation`: target allocations and suitability validation
- `holdings`: portfolio holdings and current allocation calculations
- `transactions`: immutable ledger and reversals
- `drift`: target-vs-current drift reports
- `recommendations`: rebalancing suggestions and warnings
- `audit`: action logging
- `common`: shared enums, errors, and exception handling

Entities stay behind DTOs, and controllers delegate business behavior to services.

## Tech Stack

- Java 21
- Spring Boot 3.3
- Spring Web, Spring Data JPA, Spring Security
- PostgreSQL
- Flyway
- JWT via JJWT
- OpenAPI via springdoc
- Maven
- JUnit 5, Mockito, Spring Security Test, Testcontainers
- Docker and Docker Compose

## API Documentation

Public deployment:

- Dashboard: `https://mandateiq-production.up.railway.app/dashboard/`
- Swagger UI: `https://mandateiq-production.up.railway.app/swagger-ui.html`
- OpenAPI JSON: `https://mandateiq-production.up.railway.app/v3/api-docs`

When running locally:

- Dashboard: `http://localhost:8080/dashboard/`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Dashboard

The built-in dashboard is served by Spring Boot, so it does not need a separate frontend server.

Open:

```text
http://localhost:8080/dashboard/
```

From there you can:

- Register or log in as an advisor
- Build a demo mandate in one click
- Watch animated exposure, drift, and recommendation views update from live API data
- Review client risk profile and mandate details
- View a donut chart of current exposure
- Compare target allocation against live holdings
- Run a drift report with visual threshold status
- Review buy/sell rebalance tickets
- Record and view transaction ledger entries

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

Sample drift line:

```json
{
  "assetClass": "GLOBAL_EQUITY",
  "targetPercentage": 45.00,
  "currentPercentage": 50.00,
  "driftPercentage": 5.00,
  "outsideThreshold": false
}
```

Generate recommendations:

```http
GET /api/v1/clients/{clientId}/recommendations/rebalance
Authorization: Bearer <token>
```

Sample recommendation:

```json
{
  "assetClass": "BONDS",
  "action": "BUY",
  "amount": 5000.00,
  "currentPercentage": 15.00,
  "targetPercentage": 20.00,
  "explanation": "BUY 5000.00 of BONDS to move closer to the 20.00% target.",
  "suitabilityWarnings": []
}
```

## Testing

Run the test suite:

```bash
mvn test
```

Run the full build:

```bash
mvn verify
```

Covered areas include risk scoring, allocation totals, allocation suitability, transaction immutability, drift calculation, rebalancing warnings, and protected endpoint access.

## Author

Built by Moustafa Ameen.

## Future Improvements

- Add market price ingestion and automatic holding valuation
- Add multi-currency FX conversion
- Add full integration tests for PostgreSQL/Flyway through Testcontainers
- Add pagination and filtering for large ledgers
- Add role-based team permissions for advisor firms
- Add generated API examples directly in OpenAPI annotations
- Add screenshots of Swagger UI and sample API responses
