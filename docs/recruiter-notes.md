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

## Interview Answer Scripts

These are simple ways to explain the main technical choices without overcomplicating the answer.

### Why controllers delegate to services instead of owning business logic

Controllers should mainly handle the web layer: receiving HTTP requests, validating input shape, and returning responses. The service layer handles the actual business rules, such as validating allocations or calculating drift. Keeping those separate makes the code easier to test, easier to change, and less messy because the business logic is not mixed directly into request-routing code.

Short version: controllers receive the request; services do the real work.

### How JWT authentication and advisor ownership checks protect client resources

JWT authentication proves that the request comes from a logged-in advisor. Once the token is validated, the backend knows which advisor is making the request. Ownership checks then make sure that advisor can only access clients that belong to them. So even if someone guesses another client ID, the backend should reject the request if that client is not owned by the logged-in advisor.

Short version: JWT answers "who are you?", and ownership checks answer "are you allowed to access this client?"

### How portfolio drift is calculated from target allocation and current holdings

The target allocation is where the portfolio is supposed to be, for example 45% global equity and 20% bonds. The current allocation is calculated from the actual holdings by dividing each asset-class value by the total portfolio value. Drift is the difference between current percentage and target percentage. If that difference is bigger than the threshold, the asset class is flagged.

Example: if the target for global equity is 45% and the current exposure is 52%, the drift is +7%. With a 5% threshold, that is outside the allowed range.

### How transaction reversals preserve ledger immutability

In financial-style systems, it is better not to edit or delete old transactions because that rewrites history. A reversal creates a new transaction that cancels out the original one while keeping the original record visible. That makes the ledger easier to audit because you can see what happened, when it happened, and how it was corrected.

Short version: do not rewrite financial history; append a correction.

### Why Flyway is used for repeatable database setup

Flyway stores database schema changes as versioned migration files. That means the local database, CI database, and deployed PostgreSQL database can all be created in the same way. It reduces "works on my machine" problems because schema changes are tracked in code instead of being done manually.

Short version: Flyway makes database setup predictable and repeatable.
