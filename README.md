# Personal Expense Tracker

A full-stack personal finance app built for the OneAlent internship assessment.
Users register, log daily income and expenses, categorize them, and see their balance
and monthly summaries on a dashboard.

## Features

- Add, edit and delete income and expense transactions
- Categories (food, transport, rent, salary, ...) validated against the transaction type
- Dashboard: total income, total expenses, balance, recent transactions
- Monthly expense summary by category, plus a yearly income-vs-expense chart
- Filtering by type, category and date range
- JWT authentication with access and refresh tokens (refresh token rotation)
- Every user sees only their own data (users are identified by unique email)
- Swagger / OpenAPI documentation

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.3, Spring Data JPA, Spring Security |
| Database | PostgreSQL, Flyway migrations |
| Auth | JWT (JJWT), BCrypt |
| API docs | springdoc-openapi (Swagger UI) |
| Frontend | HTML, JavaScript, Bootstrap 5, Chart.js |
| Build / tests | Gradle, JUnit 5, Mockito, Spring MVC Test |

## Architecture

```
controller  ->  service  ->  repository  ->  PostgreSQL
    |             |
   dto         mapper / entity
```

```
com.expensetracker
├── config        Security and OpenAPI configuration
├── controller    REST controllers (Auth, Transaction, Summary)
├── dao
│   ├── entity    User, Transaction, RefreshToken
│   └── repository
├── dto           request / response objects (with validation)
├── enums         TransactionType, Category
├── exception     custom exceptions and global handler
├── mapper
├── security      JWT service and authentication filter
├── service
└── util
```

## Getting started
### Run with Docker

Requires Docker Desktop. Create a `.env` file (see `.env.example`) with `DB_USERNAME`,
`DB_PASSWORD` and `JWT_SECRET`, then:

```bash
docker compose up --build -d
```

The app runs at http://localhost:8080 and Swagger UI at http://localhost:8080/swagger-ui.html.
Stop with `docker compose down` (add `-v` to also delete the database volume).
### Prerequisites

- JDK 17+
- PostgreSQL 14+

### 1. Create the database

```sql
CREATE DATABASE expense_tracker;
```

### 2. Configure (optional)

Defaults work for a local setup. Override with environment variables when needed:
Copy `.env.example` to `.env` and fill in your values. If `.env` is missing, defaults are used.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/expense_tracker` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `JWT_SECRET` | development key (at least 32 characters; always override in production) |

Rate limits can be changed in `application.properties` (`app.rate-limit.*`).
### 3. Run

```bash
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

Flyway creates the schema automatically on startup.

- App / dashboard: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### 4. Run tests

```bash
./gradlew test
```

## API overview

All endpoints except `/api/auth/**` require `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Sign in, receive access and refresh tokens |
| POST | `/api/auth/refresh` | Exchange a refresh token for a new token pair |
| POST | `/api/auth/logout` | Revoke a refresh token |
| GET | `/api/auth/me` | Current user |
| POST | `/api/transactions` | Add a transaction |
| GET | `/api/transactions` | List (filters: `type`, `category`, `from`, `to`) |
| GET | `/api/transactions/{id}` | Get one transaction |
| PUT | `/api/transactions/{id}` | Update a transaction |
| DELETE | `/api/transactions/{id}` | Delete a transaction |
| GET | `/api/summary/dashboard` | Totals, balance, recent transactions |
| GET | `/api/summary/monthly?year=&month=` | Monthly summary by category |
| GET | `/api/summary/yearly?year=` | Income and expenses for each month of a year |

All responses use a common envelope:

```json
{ "success": true, "message": "...", "data": {}, "timestamp": "..." }
```

## Security design
- Rate limiting (token bucket, in-memory): login, register and refresh allow 10 requests
  per minute per IP; all other API calls allow 100 per minute per user. Exceeding a limit
  returns `429 Too Many Requests` with `Retry-After` and `X-RateLimit-*` headers.
- Passwords are hashed with BCrypt.
- Access tokens are short-lived (15 min); refresh tokens last 7 days.
- Refresh tokens are random values stored **hashed** (SHA-256) in the database.
- Refresh token rotation: each refresh revokes the old token. Reusing a revoked token
  revokes all of that user's sessions.
- Transactions are always queried by the authenticated user's id; other users' records return 404.

## Screenshots

_Add screenshots of the login page, dashboard, transactions list and monthly summary here._

## Possible improvements

- Store the refresh token in an HttpOnly cookie
- Custom user-defined categories and budget limits
- Export to CSV / PDF
- Integration tests with Testcontainers
- Redis-backed rate limiting (for example Bucket4j) so limits are shared across several servers