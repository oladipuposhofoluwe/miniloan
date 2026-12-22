# MiniLoan

MiniLoan is a Java 21, Spring Boot modular monolith for the first customer and loan-application API slice.

## Requirements

- Java 21
- Maven 3.9+
- PostgreSQL 15+ (or a compatible PostgreSQL release)

Create a PostgreSQL database and role, for example:

```sql
CREATE USER miniloan WITH PASSWORD 'miniloan';
CREATE DATABASE miniloan OWNER miniloan;
```

The application reads database credentials and location from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Defaults point to `localhost:5432` with the example local role above. Flyway applies migrations at startup; Hibernate validates the resulting schema.

## Run

```bash
export DB_URL='jdbc:postgresql://localhost:5432/miniloan'
export DB_USERNAME='miniloan'
export DB_PASSWORD='miniloan'
mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

Create a customer:

```bash
curl -i -X POST http://localhost:8080/api/v1/customers \
  -H 'Content-Type: application/json' \
  -d '{"fullName":"Ada Lovelace","email":"ada@example.com","phoneNumber":"+2348000000000"}'
```

Submit an application for the returned customer ID:

```bash
curl -i -X POST http://localhost:8080/api/v1/loan-applications/customers/1 \
  -H 'Content-Type: application/json' \
  -d '{"requestedAmount":1250.50,"currency":"NGN","termMonths":12}'
```

Retrieve it:

```bash
curl -i http://localhost:8080/api/v1/loan-applications/1
```

## Tests

```bash
mvn test
```

Tests use an in-memory H2 database and run the same Flyway migration without requiring PostgreSQL.
