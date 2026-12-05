# CLAUDE.md
# Test PR Change2

Guidance for Claude Code when working in this repository.

## Project Overview
Single-user Blackjack game, organized as a monorepo:

| Directory   | Stack                                                                                 |
|-------------|---------------------------------------------------------------------------------------|
| `backend/`  | Java 25, Spring Boot 4, Maven, Spring Web, Spring Data JPA, PostgreSQL                 |
| `frontend/` | Angular 22.3.0, standalone components (no NgModules)                                  |
| `docs/`     | Project documentation                                                                 |

## Architecture
- The **backend owns all game logic**: deck shuffling, dealing, hit/stand rules, scoring, and score persistence. The frontend only renders state and sends player actions.
- Keep all REST endpoints under `/api/game/**`, including past results / scores at `GET /api/game/history`.
- Frontend uses standalone components only; do not introduce `NgModule`s.

## Local Database
PostgreSQL running locally:

| Setting  | Value             |
|----------|-------------------|
| Host     | `localhost`       |
| Port     | `5432`            |
| Database | `blackjack`       |
| Username | `blackjack_admin` |
| Password | `postgres`        |

JDBC URL: `jdbc:postgresql://localhost:5432/blackjack`

Configured in `backend/src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/blackjack
    username: blackjack_admin
    password: postgres
  jpa:
    hibernate:
      ddl-auto: update
```

These are local development credentials only — never reuse them for any shared or deployed environment.

Connect with psql:
```bash
psql -h localhost -p 5432 -U blackjack_admin -d blackjack
```

## Backend Commands (run from `backend/`)
```bash
./mvnw clean install          # build + run all tests
./mvnw clean package -DskipTests  # build jar without tests
./mvnw test                   # run all tests
./mvnw test -Dtest=ClassName  # run a single test class
./mvnw test -Dtest=ClassName#methodName  # run a single test method
./mvnw spring-boot:run        # start the API (http://localhost:8081, set via server.port; 8080 is taken locally)
```
Use `mvn` instead of `./mvnw` if the Maven wrapper is not present.

## Frontend Commands (run from `frontend/`)
```bash
npm ci                        # install dependencies
npx ng serve                  # dev server at http://localhost:4200
npx ng build                  # production build (output in dist/)
npx ng test                   # unit tests (watch mode)
npx ng test --watch=false     # unit tests, single run (CI)
npx ng generate component <name>  # new standalone component
```
During development, proxy `/api` requests to the backend at `http://localhost:8081` (e.g. via `proxy.conf.json` with `ng serve --proxy-config`).

## Full Build & Test
```bash
(cd backend && ./mvnw clean install) && (cd frontend && npm ci && npx ng build && npx ng test --watch=false)
```
