# ClientLedger

Production-ready full-stack client, project, and invoice management platform built for freelance software developers. Designed with **Java 21 + Spring Boot 3**, **PostgreSQL + Flyway**, **JWT security**, **RFC 7807 `ProblemDetail` error handling**, and a responsive **React + TypeScript + Tailwind CSS** dashboard.

## Features

- **Stateless JWT Authentication:** Account registration and login backed by `BCrypt` password hashing, bearer-token route protection, and strict per-user tenant isolation on every query.
- **Relational CRUD Domain:**
  - **Clients:** Manage contacts, companies, emails, and notes with search and pagination.
  - **Projects:** Link projects to clients with `HOURLY` or `FIXED` billing rates and `ACTIVE` / `PAUSED` / `COMPLETED` status filters.
  - **Invoices:** Itemized line items with automatic totals, strict status state machine (`DRAFT` → `SENT` → `PAID`), automatic overdue detection (`SENT` past `dueDate`), and draft-only edit/delete guards.
- **Dashboard Summary API & UI:** Aggregated metrics for collected revenue, pending receivables, overdue invoice count/amount, active projects, and recent invoices.
- **Standardized API Errors:** Global exception handling returning consistent RFC 7807 `application/problem+json` responses including structured validation field errors.
- **Interactive OpenAPI Docs:** Auto-generated Swagger UI with JWT Bearer authentication support.

## Architecture

```mermaid
flowchart LR
    Browser["Browser (React + TS + Tailwind)"] -->|HTTP / SPA| Nginx["Frontend Container (Nginx)"]
    Nginx -->|/api/v1/*| API["Spring Boot 3 API (Java 21)"]
    API -->|JWT Filter + Security| Controllers["REST Controllers"]
    Controllers --> Services["Domain Services & State Machine"]
    Services -->|Spring Data JPA| DB[("PostgreSQL 16 + Flyway")]
    API -->|/swagger-ui.html| Docs["Springdoc OpenAPI UI"]
```

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Security (JWT / `jjwt`), Bean Validation, Flyway, Springdoc OpenAPI, Actuator |
| **Database** | PostgreSQL 16 (production / Docker), H2 PostgreSQL-compatibility mode (fast isolated CI integration tests) |
| **Frontend** | React 18, TypeScript 5, Vite 6, Tailwind CSS 3, React Router 6, Lucide Icons |
| **Testing & CI** | JUnit 5, Spring MockMvc, AssertJ, GitHub Actions (`.github/workflows/ci.yml`) |
| **Containers** | Multi-stage Dockerfiles (Temurin 21 JRE Alpine & Nginx Alpine) + Docker Compose |

## Quick Start (1 Command with Docker Compose)

1. Create your local environment file from `.env.example` and fill in `POSTGRES_PASSWORD` and `JWT_SECRET` (at least 32 characters):

```bash
cp .env.example .env
```

2. Build and launch PostgreSQL, the Spring Boot API, and the React frontend:

```bash
docker compose up --build
```

- **Web App:** `http://localhost:3000`
- **REST API:** `http://localhost:8080/api/v1`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Health Check:** `http://localhost:8080/actuator/health`

## Local Development (Without Docker)

### Backend

Requires Java 21 and a running PostgreSQL instance matching your environment variables:

```bash
cd backend
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/clientledger
export SPRING_DATASOURCE_USERNAME=clientledger
export SPRING_DATASOURCE_PASSWORD=your-password
export JWT_SECRET=your-secret-key-at-least-32-characters-long
./mvnw spring-boot:run
```

### Frontend

```bash
cd frontend
npm install
npm run dev
```

Vite runs at `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

## Core API Endpoints

Interactive OpenAPI documentation is available at **`/swagger-ui.html`** (OpenAPI JSON at `/v3/api-docs`).

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Public | Register a new user and issue a JWT |
| `POST` | `/api/v1/auth/login` | Public | Authenticate and issue a JWT |
| `GET` | `/api/v1/auth/me` | Bearer | Fetch authenticated user profile |
| `GET` | `/api/v1/dashboard/summary` | Bearer | Aggregated revenue, pending, overdue, and active project metrics |
| `GET` | `/api/v1/clients` | Bearer | Paginated client list (`?search=&page=0&size=10`) |
| `POST` | `/api/v1/clients` | Bearer | Create a client |
| `PUT` / `DELETE` | `/api/v1/clients/{id}` | Bearer | Update or delete a client (409 if projects exist) |
| `GET` | `/api/v1/projects` | Bearer | Paginated projects (`?status=ACTIVE&clientId=&page=0&size=10`) |
| `POST` | `/api/v1/projects` | Bearer | Create a project linked to a client |
| `PUT` / `DELETE` | `/api/v1/projects/{id}` | Bearer | Update or delete a project (409 if invoices exist) |
| `GET` | `/api/v1/invoices` | Bearer | Paginated invoices (`?status=SENT&overdueOnly=true&page=0&size=10`) |
| `POST` | `/api/v1/invoices` | Bearer | Create a `DRAFT` invoice with line items |
| `PUT` / `DELETE` | `/api/v1/invoices/{id}` | Bearer | Edit or delete a `DRAFT` invoice (422 once `SENT` or `PAID`) |
| `PATCH` | `/api/v1/invoices/{id}/status` | Bearer | Advance invoice status (`DRAFT` → `SENT` → `PAID`) |

## Running Tests & Production Builds

### Backend Tests (JUnit 5 + MockMvc + Flyway)

```bash
cd backend
./mvnw test
```

### Frontend Type-Check & Build

```bash
cd frontend
npm run build
```

## AWS Deployment Architecture

ClientLedger is structured for straightforward cloud deployment on AWS:

- **Backend API:** Push the multi-stage `backend/Dockerfile` image to **Amazon ECR** and deploy on **AWS App Runner** or **Amazon ECS (Fargate)** behind an Application Load Balancer, with `/actuator/health` as the health check path.
- **Database:** Provision **Amazon RDS for PostgreSQL 16** in private subnets; Flyway applies schema migrations automatically on startup.
- **Frontend:** Build `frontend/` (`VITE_API_URL=https://api.yourdomain.com/api/v1 npm run build`), sync `frontend/dist/` to an **Amazon S3** bucket, and serve globally over HTTPS with **Amazon CloudFront** (configuring `403`/`404` → `/index.html` for SPA routing).
- **Secrets & Config:** Store `SPRING_DATASOURCE_PASSWORD` and `JWT_SECRET` in **AWS Secrets Manager** (or SSM Parameter Store) and inject them as runtime environment variables into ECS/App Runner.
