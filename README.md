# Route Optimizer

A full-stack multimodal route optimization system for the aviation industry. Finds all valid routes from point A to point B by combining ground transfers with flights, filtered by operating schedules.

![Route Optimizer Screenshot](docs/screenshot.png)

## Features

- **Route Search Engine** — Calculates all valid multi-leg routes with exactly one flight per route
- **Cartesian Combination** — Automatically generates every possible pre-transfer + flight + post-transfer combination
- **Schedule Filtering** — Only returns routes where all legs operate on the selected day of week
- **Role-Based Access** — Admin manages locations & transportations; Agency can only search routes
- **JWT Authentication** — Stateless token-based auth with Spring Security
- **Redis Caching** — Route calculations cached for 30 minutes, auto-invalidated on data changes
- **Interactive Map** — Leaflet.js map with markers and color-coded polylines per transport type
- **Swagger UI** — Full API documentation with JWT support

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Spring Boot 3.2 + Java 17 |
| Database | PostgreSQL 15 |
| Cache | Redis 7 + Spring Cache |
| Auth | JWT (HMAC-SHA) + Spring Security |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Frontend | React 18 + TypeScript + Vite |
| UI Library | Ant Design 5 |
| Map | Leaflet.js |
| Migration | Liquibase |
| Test | JUnit 5 + Mockito + AssertJ |
| Container | Docker (multi-stage) + docker-compose |

## Quick Start

### Prerequisites
- Docker & Docker Compose installed

### Run
```bash
cp .env.example .env    # then edit .env with your credentials
docker-compose up --build
```

This starts 3 containers (PostgreSQL + Redis + Application) and the app will be available at:
- **Web UI:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/swagger-ui.html

### Default Users

| Username | Password | Role | Access |
|----------|----------|------|--------|
| admin | admin123 | ADMIN | Full access (CRUD + route search) |
| agency | agency123 | AGENCY | Route search only |

## Route Algorithm

A valid route has **max 3 legs** with **exactly 1 flight**:

```
[Optional Ground Transfer] --> [FLIGHT] --> [Optional Ground Transfer]
        BUS / SUBWAY / UBER       (required)       BUS / SUBWAY / UBER
```

### Valid Route Examples
```
UBER   --> FLIGHT --> BUS       (3 legs: pre-transfer + flight + post-transfer)
FLIGHT --> BUS                  (2 legs: flight + post-transfer)
SUBWAY --> FLIGHT               (2 legs: pre-transfer + flight)
FLIGHT                          (1 leg:  direct flight)
```

### How It Works

1. Fetch all transportations operating on the selected day (single DB query)
2. Separate into flights and non-flights
3. For each flight, find matching pre-transfers (origin -> flight departure) and post-transfers (flight arrival -> destination)
4. Generate cartesian product of all valid combinations
5. Return cached results (Redis, 30min TTL)

### Example: Istanbul Taksim -> London Wembley (Friday)

```
Flight 1: IST -> LHR
  Pre:  UBER, BUS, SUBWAY (3)  x  Post: BUS, UBER (2)  =  6 routes

Flight 2: SAW -> LHR
  Pre:  BUS (1)                x  Post: BUS, UBER (2)  =  2 routes

Flight 3: IST -> LGW
  Pre:  UBER, BUS, SUBWAY (3)  x  Post: UBER (1)       =  3 routes

Total: 11 routes
```

## API Endpoints

### Authentication
```
POST   /api/auth/login                    Public
```

### Locations (Admin only)
```
GET    /api/locations                     List all locations
GET    /api/locations/{id}                Get location by ID
POST   /api/locations                     Create location
PUT    /api/locations/{id}                Update location
DELETE /api/locations/{id}                Delete location
```

### Transportations (Admin only)
```
GET    /api/transportations               List all transportations
GET    /api/transportations/{id}          Get transportation by ID
POST   /api/transportations               Create transportation
PUT    /api/transportations/{id}          Update transportation
DELETE /api/transportations/{id}          Delete transportation
```

### Route Search (All authenticated users)
```
GET    /api/routes?origin={code}&destination={code}&date={yyyy-MM-dd}
```

## Project Structure

```
├── docker-compose.yml                    # PostgreSQL + Redis + App
├── Dockerfile                            # Multi-stage: Node -> Maven -> JRE
├── pom.xml
├── frontend/
│   └── src/
│       ├── api/                          # Axios client + JWT interceptor
│       ├── components/                   # Layout, ProtectedRoute, RouteMap
│       ├── context/                      # AuthContext (React Context + localStorage)
│       ├── pages/                        # Login, Locations, Transportations, Routes
│       └── types/                        # TypeScript interfaces
└── src/main/java/com/thy/route/
    ├── config/                           # SecurityConfig, RedisConfig, SwaggerConfig
    ├── security/                         # JwtProvider, JwtAuthFilter, EntryPoint
    ├── entity/                           # Location, Transportation, User
    ├── dto/                              # Request/Response DTOs with validation
    ├── repository/                       # Spring Data JPA (native JSONB queries)
    ├── service/                          # RouteService (core algorithm), CRUD services
    ├── controller/                       # REST controllers
    └── exception/                        # GlobalExceptionHandler
```

## Local Development

```bash
# Prerequisites: PostgreSQL and Redis running locally

# Backend
./mvnw spring-boot:run

# Frontend (dev server with proxy to :8080)
cd frontend && npm install && npm run dev

# Run tests (29 tests covering route algorithm)
./mvnw test
```

## Architecture Documentation

See [ARCHITECTURE.md](ARCHITECTURE.md) for detailed technical documentation covering:
- Route algorithm step-by-step walkthrough
- JWT authentication flow
- Redis caching strategy
- Database schema and Liquibase migrations
- Frontend architecture
- Scalability analysis
