# AI Fitness Microservices

Java 17 and Spring Boot project with two independently run services:

- `userservice` owns user accounts and will own fitness profile data.
- `aiservice` will generate fitness plans and currently has no domain functionality.

## Prerequisites

- Java 17
- Docker with Docker Compose

## Start local PostgreSQL

Copy `.env.example` to `.env` (the example values are for local development only), then run from the project root:

```powershell
docker compose up -d postgres
```

The database is exposed on port `5432` by default and persists in the `fitness-postgres-data` volume.

## Run the services

Open separate terminals from the project root. The services read database settings from environment variables. In PowerShell, load the example settings into each terminal with:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/fitness'
$env:DB_USERNAME = 'fitness'
$env:DB_PASSWORD = 'fitness-local'
```

Then start the user service:

```powershell
cd userservice
./mvnw.cmd spring-boot:run
```

Start the AI service in another terminal:

```powershell
cd aiservice
./mvnw.cmd spring-boot:run
```

`userservice` uses port `8081`; `aiservice` uses port `8082`.

## Configuration

| Variable | Default | Used by |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/fitness` | userservice |
| `DB_USERNAME` | `fitness` | userservice |
| `DB_PASSWORD` | `fitness-local` | userservice |
| `POSTGRES_DB` | `fitness` | Docker Compose |
| `POSTGRES_USER` | `fitness` | Docker Compose |
| `POSTGRES_PASSWORD` | `fitness-local` | Docker Compose |
| `POSTGRES_PORT` | `5432` | Docker Compose host port |

The checked-in defaults are intended only for local development. Provide production credentials through a secrets manager or deployment environment. `userservice` applies versioned Flyway migrations at startup and Hibernate validates the mapped schema.

## User and fitness profile API

With PostgreSQL running and `userservice` started:

- `POST http://localhost:8081/api/v1/users` registers an account and optionally its fitness profile.
- `GET http://localhost:8081/api/v1/users/{id}` retrieves the public user/profile representation.
- `PUT http://localhost:8081/api/v1/users/{id}/fitness-profile` creates or replaces profile values.

Registration body example:

```json
{
  "email": "alex@example.com",
  "password": "change-this-password",
  "firstName": "Alex",
  "lastName": "Morgan",
  "goals": "Build strength and improve general fitness",
  "experienceLevel": "BEGINNER",
  "availableEquipment": "Dumbbells, resistance bands",
  "preferences": "Three 45-minute sessions per week"
}
```

Passwords are BCrypt-hashed before storage and are never included in API responses. Authentication and authorization are not implemented yet, so the ID-based read/update endpoints are for local development only and must be protected before exposing the service to users.
