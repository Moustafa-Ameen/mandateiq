# Recruiter Notes

MandateIQ is designed to be reviewed quickly by technical recruiters and internship interviewers.

## Two-Minute Review Path

1. Open the live dashboard: https://mandateiq-production.up.railway.app/dashboard/
2. Click `Build Demo Mandate`.
3. Run drift analysis and generate rebalance recommendations.
4. Open Swagger UI: https://mandateiq-production.up.railway.app/swagger-ui.html
5. Scan the README recruiter snapshot and CI badge.

## Technical Review Path

- Security: `src/main/java/com/example/portfolio/auth`
- Domain rules: `risk`, `allocation`, `drift`, `recommendations`
- Persistence: JPA entities/repositories plus Flyway migrations under `src/main/resources/db/migration`
- Tests: `src/test/java/com/example/portfolio`
- CI: `.github/workflows/ci.yml`

## Resume Bullets

- Built MandateIQ, a Java 21/Spring Boot wealth-management platform with JWT authentication, PostgreSQL/Flyway persistence, Swagger documentation, Docker deployment, and a live advisor dashboard.
- Implemented domain services for suitability checks, target allocation validation, portfolio drift reporting, immutable transaction ledgers, and rebalance recommendations.
- Added automated test coverage for risk scoring, allocation rules, drift calculations, recommendation logic, protected endpoints, and Flyway/PostgreSQL integration, with CI running Maven verify on GitHub Actions.

## Interview Talking Points

- Why controllers delegate to services instead of owning business logic.
- How JWT authentication and advisor ownership checks protect client resources.
- How portfolio drift is calculated from target allocation and current holdings.
- How transaction reversals preserve ledger immutability.
- Why Flyway is used for repeatable database setup across local, CI, and deployed environments.
