# AI Fitness Microservices

A complete microservices platform for AI-powered fitness planning, built with **Java 17**, **Spring Boot 3.4**, and **Spring Cloud Gateway**. Features JWT authentication, AI-generated workout plans via OpenAI, distributed tracing, metrics, and full CI/CD pipeline.

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        API Gateway (8080)                           │
│              Spring Cloud Gateway + JWT Filter + Rate Limiting      │
└─────────────────────────────┬───────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        ▼                     ▼                     ▼
┌───────────────┐     ┌───────────────┐     ┌───────────────┐
│ userservice   │     │ aiservice     │     │ Observability │
│ (8081)        │     │ (8082)        │     │ Stack         │
│               │     │               │     │               │
│ • Auth        │     │ • AI Plans    │     │ • Prometheus  │
│ • Profiles    │     │ • Generation  │     │   (9090)      │
│               │     │               │     │ • Grafana     │
└───────┬───────┘     └───────┬───────┘     │   (3000)      │
        │                     │             │ • Tempo       │
        └─────────────────────┼─────────────│   (3200)      │
                              ▼             │ • Loki        │
                       ┌───────────────┐     │   (3100)      │
                       │ PostgreSQL    │     │ • OTEL Coll.  │
                       │ (5432)        │     │   (4317/18)   │
                       └───────────────┘     └───────────────┘
```

## Services

| Service | Port | Description |
|---------|------|-------------|
| **gateway** | 8080 | Spring Cloud Gateway — single entry point, JWT validation, rate limiting (Redis), CORS |
| **userservice** | 8081 | User registration, authentication (JWT), fitness profile management |
| **aiservice** | 8082 | AI-powered fitness plan generation (OpenAI GPT-4o-mini), plan CRUD |
| **postgres** | 5432 | Shared database (Flyway migrations per service) |
| **redis** | 6379 | Rate limiter backend for gateway |

## Quick Start

### Prerequisites
- **Docker** + **Docker Compose** (v2+)
- **OpenAI API key** (for AI plan generation)

### 1. Clone & Configure
```bash
git clone https://github.com/iamchirag06/AI-Fitness-MicroService-Project.git
cd AI-Fitness-MicroService-Project

# Copy environment template and add your OpenAI key
cp .env.example .env
# Edit .env → set OPENAI_API_KEY=sk-...
```

### 2. Start Full Stack
```bash
docker compose up -d
```

### 3. Verify Services
| Service | URL | Health Check |
|---------|-----|--------------|
| **Gateway** | http://localhost:8080 | `GET /actuator/health` |
| **Userservice** | http://localhost:8081 | `GET /actuator/health` |
| **Aiservice** | http://localhost:8082 | `GET /actuator/health` |
| **Grafana** | http://localhost:3000 | admin / admin |
| **Prometheus** | http://localhost:9090 | — |
| **Swagger (Gateway)** | http://localhost:8080/swagger-ui.html | — |

---

## API Reference

### Authentication (via Gateway)
All endpoints except `/auth/**` and `/actuator/health` require JWT.

```bash
# Register
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "securePassword123",
    "firstName": "John",
    "lastName": "Doe",
    "goals": "Build muscle and improve endurance",
    "experienceLevel": "INTERMEDIATE",
    "availableEquipment": "Dumbbells, barbell, pull-up bar",
    "preferences": "4 days/week, 60 min sessions"
  }'

# Login → returns accessToken + refreshToken
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com", "password": "securePassword123"}'

# Refresh access token
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "<refresh_token>"}'

# Get profile (authenticated)
curl -H "Authorization: Bearer <access_token>" \
  http://localhost:8080/api/v1/users/<user_id>

# Update fitness profile
curl -X PUT http://localhost:8080/api/v1/users/<user_id>/fitness-profile \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"goals": "New goal", "experienceLevel": "ADVANCED"}'
```

### Fitness Plans (AI Service)
```bash
# Generate AI plan (uses user's fitness profile)
curl -X POST http://localhost:8080/api/v1/plans/generate \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{"planName": "Strength Builder", "additionalNotes": "Focus on compound lifts"}'

# List plans (paginated)
curl -H "Authorization: Bearer <access_token>" \
  "http://localhost:8080/api/v1/plans?page=0&size=10&sortBy=createdAt&sortDir=DESC"

# Get plan details
curl -H "Authorization: Bearer <access_token>" \
  http://localhost:8080/api/v1/plans/<plan_id>

# Filter by status
curl -H "Authorization: Bearer <access_token>" \
  http://localhost:8080/api/v1/plans/status/ACTIVE

# Update status
curl -X PUT "http://localhost:8080/api/v1/plans/<plan_id>/status?status=ACTIVE" \
  -H "Authorization: Bearer <access_token>"

# Delete plan
curl -X DELETE http://localhost:8080/api/v1/plans/<plan_id> \
  -H "Authorization: Bearer <access_token>"
```

### Example AI Plan Response
```json
{
  "id": "uuid",
  "userId": "uuid",
  "name": "Strength Builder",
  "description": "4-day compound-focused strength program...",
  "status": "DRAFT",
  "version": 1,
  "workoutDays": [
    {
      "id": "uuid",
      "dayOfWeek": 0,
      "name": "Monday - Upper Body Push",
      "notes": "Focus on progressive overload",
      "displayOrder": 0,
      "exercises": [
        {
          "name": "Bench Press",
          "sets": 4,
          "reps": "6-8",
          "weightKg": 80.0,
          "restSeconds": 120,
          "notes": "Controlled eccentric",
          "displayOrder": 0
        }
      ]
    }
  ],
  "createdAt": "2026-12-10T10:00:00",
  "updatedAt": "2026-12-10T10:00:00"
}
```

---

## Configuration

### Environment Variables (`.env`)
```bash
# Database
POSTGRES_DB=fitness
POSTGRES_USER=fitness
POSTGRES_PASSWORD=fitness-local
POSTGRES_PORT=5432

# JWT (use strong random string in production!)
JWT_SECRET=your-super-secret-jwt-key-min-32-chars-long

# OpenAI (required for AI plans)
OPENAI_API_KEY=sk-your-openai-key
OPENAI_MODEL=gpt-4o-mini

# CORS (production: restrict to your domain)
CORS_ALLOWED_ORIGINS=https://your-app.com

# Grafana
GRAFANA_PASSWORD=admin
```

### Service Ports
| Service | Internal | External (docker) |
|---------|----------|-------------------|
| Gateway | 8080 | 8080 |
| Userservice | 8081 | 8081 |
| Aiservice | 8082 | 8082 |
| PostgreSQL | 5432 | 5432 |
| Redis | 6379 | 6379 |
| Prometheus | 9090 | 9090 |
| Grafana | 3000 | 3000 |
| Tempo | 3200 | 3200 |
| Loki | 3100 | 3100 |
| OTEL Collector | 4317/4318 | 4317/4318 |

---

## Observability Stack

### Metrics (Prometheus + Grafana)
- **Prometheus** scrapes `/actuator/prometheus` from all services
- **Grafana** pre-provisioned with dashboards:
  - JVM heap/non-heap, threads, GC
  - HTTP request rate, latency (p95/p99), error rates
  - Service health (UP/DOWN)

### Distributed Tracing (Tempo)
- **OpenTelemetry Collector** receives traces via OTLP (gRPC 4317, HTTP 4318)
- **Tempo** stores traces, queryable via Grafana
- W3C TraceContext propagated across gateway → services

### Logging (Loki)
- JSON structured logs with `traceId`, `spanId`, `userId`
- Correlated with traces in Grafana

### Access
```bash
# Grafana
open http://localhost:3000  # admin / admin (or GRAFANA_PASSWORD)

# Prometheus
open http://localhost:9090

# Tempo
open http://localhost:3200
```

---

## Local Development

### Hot Reload (Spring Boot DevTools)
```bash
# Uses docker-compose.override.yml for volume mounts
cp docker-compose.override.yml.example docker-compose.override.yml
docker compose up -d
```

### Debug Ports
| Service | Port |
|---------|------|
| userservice | 5005 |
| aiservice | 5006 |
| gateway | 5007 |

Attach your IDE remote debugger to `localhost:<port>`.

### Run Without Docker (Manual)
```bash
# Terminal 1: PostgreSQL + Redis
docker compose up -d postgres redis

# Terminal 2: Userservice
cd userservice
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 3: Aiservice
cd aiservice
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 4: Gateway
cd gateway
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

---

## Testing

### Unit + Integration Tests
```bash
# All services
cd userservice && ./mvnw verify
cd aiservice && ./mvnw verify
cd gateway && ./mvnw verify
```

### Testcontainers
Integration tests spin up real PostgreSQL containers automatically.

---

## CI/CD Pipeline

**GitHub Actions** (`.github/workflows/ci-cd.yml`)

| Stage | Description |
|-------|-------------|
| **Build & Test** | Maven compile + unit/integration tests (Testcontainers) |
| **Security Scan** | Trivy (container vulns) + OWASP Dependency Check |
| **Docker Build** | Multi-stage builds → push to `ghcr.io` |
| **Integration Tests** | Full stack via `docker-compose.ci.yml` |
| **Deploy Staging** | On `develop` branch |
| **Deploy Production** | On `main` branch (manual approval) |

### Required Secrets (GitHub Settings → Secrets)
| Secret | Description |
|--------|-------------|
| `GITHUB_TOKEN` | Auto-provided for registry push |
| `OPENAI_API_KEY` | For AI plan generation in tests |

---

## Security

| Feature | Implementation |
|---------|----------------|
| **Authentication** | JWT (HS256), 15min access / 7d refresh tokens |
| **Password Hashing** | BCrypt (Spring Security Crypto) |
| **Rate Limiting** | Redis-backed token bucket (per-user/IP) |
| **CORS** | Configurable origins, credentials enabled |
| **Input Validation** | Jakarta Bean Validation on all DTOs |
| **Error Handling** | RFC 7807 ProblemDetail (no stack traces) |
| **Secrets** | Environment variables / Docker secrets / Vault |

---

## Project Structure

```
AI-Fitness-MicroService-Project/
├── userservice/              # User auth + profiles
│   ├── src/main/java/com/fitness/userservice/
│   │   ├── controller/       # AuthController, UserController
│   │   ├── service/          # UserService (JWT, BCrypt)
│   │   ├── security/         # JwtService, JwtAuthenticationFilter
│   │   ├── repository/       # UserRepository (+ @EntityGraph)
│   │   ├── model/            # User, FitnessProfile, enums
│   │   └── dto/              # Request/Response records
│   ├── src/main/resources/
│   │   ├── db/migration/     # Flyway V1__create_users_and_fitness_profiles.sql
│   │   └── application.properties
│   ├── Dockerfile / Dockerfile.local
│   └── pom.xml
│
├── aiservice/                # AI plan generation
│   ├── src/main/java/com/fitness/aiservice/
│   │   ├── controller/       # PlanController (paginated)
│   │   ├── service/          # PlanGenerationService (Spring AI + Jackson)
│   │   ├── client/           # UserServiceClient (RestClient + Resilience4j)
│   │   ├── repository/       # FitnessPlanRepository (fetch joins + pagination)
│   │   ├── model/            # FitnessPlan, WorkoutDay, Exercise
│   │   ├── dto/              # GeneratePlanRequest, PageResponse, LlmPlanResponse
│   │   └── config/           # OpenAPI, Security, WebClient
│   ├── src/main/resources/
│   │   ├── db/migration/     # Flyway V1__create_fitness_plans.sql
│   │   └── application.properties
│   ├── Dockerfile / Dockerfile.local
│   └── pom.xml
│
├── gateway/                  # Spring Cloud Gateway
│   ├── src/main/java/com/fitness/gateway/
│   │   ├── filter/           # JwtAuthGatewayFilterFactory, GlobalExceptionHandler
│   │   └── config/           # RateLimiterConfig (Redis)
│   ├── src/main/resources/application.yml  # Routes, CORS, rate limits
│   ├── Dockerfile / Dockerfile.local
│   └── pom.xml
│
├── observability/            # Prometheus, Grafana, Tempo, Loki, OTEL
│   ├── prometheus/prometheus.yml
│   ├── grafana/dashboards/   # Pre-built dashboard JSON
│   ├── grafana/datasources/  # Prometheus, Tempo, Loki provisioning
│   ├── tempo/tempo.yaml
│   ├── loki/loki.yaml
│   └── otel-collector/otel-collector-config.yaml
│
├── docker-compose.yml        # Full stack
├── docker-compose.ci.yml     # CI-optimized
├── docker-compose.override.yml.example  # Local dev overrides
├── .env.example              # Environment template
├── .github/workflows/ci-cd.yml
└── README.md
```

---

## Troubleshooting

| Issue | Solution |
|-------|----------|
| `Connection refused` to services | Wait for healthchecks: `docker compose ps` — all should show `healthy` |
| AI plan generation fails | Verify `OPENAI_API_KEY` in `.env`; check aiservice logs: `docker compose logs aiservice` |
| JWT validation fails | Ensure all services share same `JWT_SECRET` |
| Rate limit hit | Check Redis: `docker exec fitness-redis redis-cli MONITOR` |
| Tracing not showing | Verify OTEL collector receives: `docker compose logs otel-collector` |

---

## License

MIT License — see [LICENSE](LICENSE) for details.

---

## Contributing

1. Fork the repository
2. Create feature branch: `git checkout -b feature/amazing-feature`
3. Commit changes: `git commit -m 'feat: add amazing feature'`
4. Push to branch: `git push origin feature/amazing-feature`
5. Open a Pull Request

---

## Links

- **Main Repo**: https://github.com/iamchirag06/AI-Fitness-MicroService-Project
- **Issues**: https://github.com/iamchirag06/AI-Fitness-MicroService-Project/issues
- **Actions**: https://github.com/iamchirag06/AI-Fitness-MicroService-Project/actions