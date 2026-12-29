# FinSight AI Backend

Spring Boot REST API for the FinSight AI personal finance platform. The backend uses Java 21, Spring Data JPA, and PostgreSQL.

## Requirements

- Java 21
- PostgreSQL
- Maven (or the included Maven wrapper)

## Configuration

Set `DB_USERNAME`, `DB_PASSWORD`, and `FINSIGHT_JWT_SECRET` in the environment. Create the `finsight_db` PostgreSQL database before starting the application.

## Run locally

```powershell
./mvnw.cmd spring-boot:run
```

The API listens on port 8080 by default. Flyway manages schema migrations under `src/main/resources/db/migration`.
