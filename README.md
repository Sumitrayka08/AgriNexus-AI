# AgriNexus AI

[![AgriNexus AI CI](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml/badge.svg)](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml)

> **Intelligent Farm Advisory & Agricultural Management Platform**

AgriNexus AI is a full-stack, role-based agricultural management platform combining a React/Vite web portal, a Spring Boot REST API with stateless JWT authentication and RBAC, a MySQL relational persistence layer, a custom RAG agricultural assistant, and a PyTorch MobileNetV2 plant leaf disease classification microservice.

---

## Architecture

```mermaid
flowchart TD
    Client["Browser Client (React 19 + Vite SPA)"]

    subgraph Frontend ["frontend/ (Vercel / Nginx)"]
        UI["Farmer / Expert / Admin Portals"]
        Axios["Axios Client + JWT Interceptor"]
    end

    subgraph Backend ["backend/ (Spring Boot 4.1.1 / Java 17)"]
        Security["Spring Security + JJWT 0.12.6 + RBAC"]
        Controllers["REST Controllers (/api/**)"]
        Swagger["Springdoc OpenAPI / Swagger UI"]
        RuleEngine["Agronomic Crop Recommendation Engine"]
        RagEngine["Jaccard Vector Search + LLM / Fallback RAG"]
        UploadGuard["5 MB JPG/PNG Magic-Byte Upload Validator"]
    end

    subgraph AIService ["ai-services/ (FastAPI + PyTorch)"]
        FastAPI["FastAPI (/health, /predict)"]
        MobileNet["MobileNetV2 (38 Disease Classes, CPU)"]
        Remedies["Disease Remedy Lookup"]
    end

    subgraph Database ["database/ (MySQL 8.0 / Aiven Cloud)"]
        MySQL[("agrinexus_db (13 Tables)")]
    end

    ExternalLLM["Optional OpenAI-Compatible LLM API"]

    Client -->|HTTPS| UI
    UI --> Axios
    Axios -->|REST + Bearer JWT| Security
    Security --> Controllers
    Controllers --> RuleEngine
    Controllers --> RagEngine
    Controllers --> UploadGuard
    Controllers --> MySQL
    UploadGuard -->|multipart/form-data POST /predict| FastAPI
    FastAPI --> MobileNet --> Remedies
    RagEngine -.->|If LLM_API_KEY set| ExternalLLM
```

---

## Tech Stack

| Layer | Technologies & Versions |
| :--- | :--- |
| **Frontend** | React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios `1.20`, Lucide React `1.52`, Oxlint |
| **Backend** | Java `17`, Spring Boot `4.1.1`, Spring Security (Stateless JWT + RBAC), Spring Data JPA / Hibernate, JJWT `0.12.6`, Springdoc OpenAPI `3.2.1` |
| **AI Microservice** | Python `3.11` (`>=3.10`), FastAPI `>=0.100`, Uvicorn `>=0.22`, PyTorch `>=2.0`, Torchvision `>=0.15` (MobileNetV2, 38 classes), Pillow |
| **Database** | MySQL `8.0` (`agrinexus_db`, Aiven Cloud MySQL in production; H2 in-memory for automated tests) |
| **DevOps & CI/CD** | Docker & Docker Compose, GitHub Actions CI ([ci.yml](.github/workflows/ci.yml)), Render ([render.yaml](render.yaml)), Vercel ([frontend/vercel.json](frontend/vercel.json)) |

---

## Features

- **Authentication & Role-Based Access Control**: Stateless JWT Bearer auth (`24h` expiry), BCrypt password hashing, custom JSON `401`/`403` error handlers, fail-fast `JWT_SECRET` startup validation (`>= 32` chars), and server-side RBAC across `FARMER`, `EXPERT`, and `ADMIN` roles.
- **Farmer Portal**:
  - Multi-farm registration and profile management
  - Crop lifecycle tracking (variety, season, sowing & expected harvest dates, status)
  - Soil test logs (pH, N, P, K, organic matter, moisture) and irrigation schedules
  - Rule-based **Crop Recommendation** engine driven by NPK, pH, temperature, humidity, and rainfall
  - **Leaf Disease Scanner**: Strict 5 MB JPG/PNG upload validation (extension + MIME + magic bytes + server-generated UUID filename) forwarded to PyTorch MobileNetV2 with saved scan history
  - **Expert Q&A Tickets**: Submit agronomy questions and track responses (owner-isolated per farmer)
  - **AI Farm Assistant (RAG)**: Conversational assistant backed by MySQL `knowledge_chunks` Jaccard search with external LLM support and built-in fallback RAG mode
- **Agriculture Expert Portal**: View open/pending farmer tickets, inspect query context, and submit solutions (`EXPERT` / `ADMIN`).
- **Administrator Portal**: Manage users and roles, view platform analytics, and curate/index RAG knowledge documents (`ADMIN` only).

---

## Folder Structure

```text
AgriNexus-AI/
├── .github/workflows/
│   └── ci.yml                 # CI pipeline (backend, frontend, ai-services)
├── ai-services/               # FastAPI + PyTorch MobileNetV2 microservice
│   ├── model/                 # mobilenetv2_plant.pth (8.9 MB) & class_names.json
│   ├── services/              # Inference preprocessing & prediction service
│   ├── utils/                 # 38-class remedy mappings
│   ├── app.py                 # FastAPI entrypoint (/, /health, /predict)
│   ├── Dockerfile
│   ├── requirements.txt
│   └── .env.example
├── backend/                   # Spring Boot 4 REST API
│   ├── .mvn/                  # Maven wrapper config
│   ├── src/main/java/com/agrinexus/
│   │   ├── config/            # SecurityConfig, JwtAuthenticationFilter, OpenApiConfig, DataSourceConfig, DataInitializer
│   │   ├── controller/        # 13 REST controllers (/api/**)
│   │   ├── dto/               # Validated request/response DTOs
│   │   ├── entity/            # 13 JPA entities + Role enum
│   │   ├── exception/         # GlobalExceptionHandler
│   │   ├── repository/        # Spring Data JPA repositories
│   │   └── service/           # Business, JWT, RAG, AI client, & rule-engine services
│   ├── src/test/java/com/agrinexus/ # Unit & MockMvc RBAC/OpenAPI/Upload tests (H2)
│   ├── uploads/               # Runtime image upload staging (.gitkeep)
│   ├── Dockerfile             # Multi-stage Java 17 image
│   ├── pom.xml
│   └── .env.example
├── database/
│   └── schema.sql             # MySQL 8.0 DDL (13 tables)
├── docs/
│   ├── ai.md                  # Computer vision & RAG fallback architecture
│   ├── api.md                 # REST API endpoints & auth summary
│   ├── architecture.md        # System architecture details
│   ├── database.md            # Schema, ERD & Flyway production guidance
│   └── development.md         # Detailed local dev & testing guide
├── frontend/                  # React 19 + Vite SPA
│   ├── src/
│   │   ├── components/        # Navbar, Sidebar, ProtectedRoute, Alert, StatCard
│   │   ├── context/           # AuthContext
│   │   ├── pages/             # Auth, Farmer, Expert, and Admin portals
│   │   └── services/          # Axios client + 11 domain API modules
│   ├── Dockerfile             # Multi-stage Vite + Nginx build
│   ├── nginx.conf             # SPA fallback routing
│   ├── vercel.json            # Vercel build & SPA rewrites
│   ├── package.json
│   └── .env.example
├── scripts/                   # End-to-end API verification scripts (env-var driven)
│   ├── test_security.py
│   └── test_user_flow.py
├── .env.example               # Root template for Docker Compose & local dev
├── .gitattributes
├── .gitignore
├── docker-compose.yml         # Full-stack local orchestration with healthchecks
├── render.yaml                # Unified Render Blueprint (backend + ai-services)
└── README.md
```

---

## Screenshots

> Add UI screenshots to `docs/images/` (or similar) and update the links below before final submission.

| Portal | Preview |
| :--- | :--- |
| **Farmer Dashboard & Crop Scanner** | _Placeholder: `docs/images/farmer-dashboard.png`_ |
| **RAG AI Farming Assistant** | _Placeholder: `docs/images/rag-assistant.png`_ |
| **Expert Q&A Portal** | _Placeholder: `docs/images/expert-portal.png`_ |
| **Admin Analytics & Knowledge Base** | _Placeholder: `docs/images/admin-dashboard.png`_ |

---

## Local Setup

### Option 1: Docker Compose (Recommended)

1. Copy the root environment template and fill in your local passwords and a 32+ character `JWT_SECRET`:
   ```bash
   cp .env.example .env
   ```
2. Build and start MySQL, AI Service, Spring Boot Backend, and React Frontend:
   ```bash
   docker compose up --build
   ```
3. Access the running services:
   - **Frontend**: `http://localhost:5173`
   - **Backend API**: `http://localhost:8080/api`
   - **Backend Health**: `http://localhost:8080/api/health`
   - **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`
   - **AI Service Health**: `http://localhost:8000/health`

### Option 2: Without Docker (Manual Local Run)

Prerequisites: **Java 17**, **Maven 3.8+** (or `./backend/mvnw`), **Node.js 20+**, **Python 3.10+**, and **MySQL 8.0+**.

1. **MySQL**: Create the database `agrinexus_db` (`CREATE DATABASE agrinexus_db;`) and optionally load [`database/schema.sql`](database/schema.sql).
2. **AI Microservice**:
   ```bash
   cd ai-services
   python -m venv venv
   # Windows: .\venv\Scripts\activate | Linux/macOS: source venv/bin/activate
   pip install -r requirements.txt
   uvicorn app:app --host 0.0.0.0 --port 8000 --reload
   ```
3. **Spring Boot Backend**:
   ```bash
   cd backend
   # Set DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET (min 32 chars), AI_SERVICE_URL=http://localhost:8000
   ./mvnw spring-boot:run
   ```
4. **React Frontend**:
   ```bash
   cd frontend
   cp .env.example .env.local   # Sets VITE_API_BASE_URL=http://localhost:8080/api
   npm install
   npm run dev
   ```

See [`docs/development.md`](docs/development.md) for test commands and verification scripts in [`scripts/`](scripts/).

---

## Environment Variables

| Variable | Service | Required | Description |
| :--- | :--- | :--- | :--- |
| `DB_URL` | Backend | Yes | JDBC MySQL URL (or `mysql://` URI auto-normalized by `DataSourceConfig`) |
| `DB_USERNAME` | Backend / MySQL | Yes | MySQL username (defaults to `avnadmin` in `application.properties`, `agrinexus` in Compose) |
| `DB_PASSWORD` | Backend / MySQL | Yes | MySQL user password |
| `JWT_SECRET` | Backend | Yes | HMAC-SHA JWT signing secret (**must be at least 32 characters**; app fails fast if missing/short) |
| `PORT` | Backend / AI | No | HTTP server port (`8080` backend default, `8000` local AI default; injected by Render) |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Backend | No | Hibernate DDL mode (`update` for dev; use Flyway + `validate` in prod) |
| `AI_SERVICE_URL` | Backend | No | Base URL of FastAPI microservice (e.g. `http://localhost:8000` locally or Render URL) |
| `LLM_API_KEY` | Backend | No | Optional OpenAI-compatible API key; when empty, RAG uses built-in fallback mode |
| `LLM_API_URL` | Backend | No | Optional chat completions endpoint (defaults to OpenAI endpoint if `LLM_API_KEY` is set) |
| `LLM_MODEL` | Backend | No | Optional LLM model name (defaults to `gpt-3.5-turbo` if `LLM_API_KEY` is set) |
| `ADMIN_PASSWORD` | Backend | No | Optional initial seed password for `admin@agrinexus.com` (skipped with warning if unset) |
| `EXPERT_PASSWORD` | Backend | No | Optional initial seed password for `expert@agrinexus.com` (skipped with warning if unset) |
| `FARMER_PASSWORD` | Backend | No | Optional initial seed password for `farmer@agrinexus.com` (skipped with warning if unset) |
| `MYSQL_DATABASE` | MySQL (Docker) | No | Initial database name in Docker Compose (defaults to `agrinexus_db`) |
| `MYSQL_ROOT_PASSWORD` | MySQL (Docker) | Yes (Docker) | MySQL root password for the Docker container |
| `VITE_API_BASE_URL` | Frontend | Yes (Prod) | Public backend API base URL baked into Vite bundle (e.g. `http://localhost:8080/api`) |

---

## API Overview & Swagger

Interactive OpenAPI 3 documentation with JWT **Authorize (`bearerAuth`)** support is exposed directly by the Spring Boot backend:

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html` (or `<backend-url>/swagger-ui/index.html`)
- **OpenAPI Spec**: `http://localhost:8080/v3/api-docs`
- **Public Health Check**: `GET /api/health` → `{"status":"UP"}`

Core endpoint groups (full reference in [`docs/api.md`](docs/api.md)):
- **Auth (`/api/auth`)**: `POST /register`, `POST /login`, `GET /me`
- **Farmer & Land (`/api/farmer/profile`, `/api/farms`, `/api/crops`, `/api/soil`, `/api/irrigation`)**: Authenticated CRUD & farm isolation
- **AI Modules (`/api/recommendations`, `/api/crop-image/analyze`, `/api/crop-image/history`, `/api/assistant/chat`, `/api/assistant/conversations`)**
- **Expert Q&A (`/api/expert/queries`)**: Farmers submit (`POST /`) and read their own (`GET /my`, `GET /{id}`); `EXPERT`/`ADMIN` manage all/available tickets and respond
- **Admin (`/api/admin/users`, `/api/admin/analytics`, `/api/admin/knowledge`)**: Strictly restricted to `ROLE_ADMIN`

---

## Deployment Guide

### 1. Backend & AI Service on Render ([`render.yaml`](render.yaml))
1. Connect the `AgriNexus-AI` repository to Render (via **Blueprint** using root `render.yaml`, or two separate Web Services on branch `main`):
   - **Backend Service (`agrinexus-backend`)**:
     - **Runtime**: `Docker` | **Root Directory**: `backend` | **Dockerfile Path**: `./Dockerfile`
     - **Health Check Path**: `/api/health`
     - **Build Filter**: `backend/**`
     - **Environment Variables**: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (`>= 32` chars), `AI_SERVICE_URL`, `SPRING_JPA_HIBERNATE_DDL_AUTO`, optional `LLM_API_KEY` / `ADMIN_PASSWORD` / `EXPERT_PASSWORD` / `FARMER_PASSWORD`.
   - **AI Service (`agrinexus-ai-service`)**:
     - **Runtime**: `Python 3` | **Root Directory**: `ai-services`
     - **Build Command**: `pip install -r requirements.txt`
     - **Start Command**: `uvicorn app:app --host 0.0.0.0 --port $PORT`
     - **Health Check Path**: `/health` | **Build Filter**: `ai-services/**`

### 2. Frontend on Vercel ([`frontend/vercel.json`](frontend/vercel.json))
1. Connect the `AgriNexus-AI` GitHub repository in Vercel (**Settings → Git**).
2. Set **Root Directory** to `frontend`.
3. Confirm Framework Preset `Vite`, Build Command `npm run build`, Output Directory `dist` (configured in `frontend/vercel.json` along with SPA rewrites).
4. Add Environment Variable `VITE_API_BASE_URL=https://<your-render-backend>.onrender.com/api` and redeploy.
5. Ensure your deployed Vercel frontend origin matches `SecurityConfig.java`'s allowed CORS origins.

---

## Documentation

- [System Architecture](docs/architecture.md)
- [Database Schema & Migrations](docs/database.md)
- [REST API Reference](docs/api.md)
- [AI & ML Subsystems](docs/ai.md)
- [Development & Testing Guide](docs/development.md)

---

## Roadmap

- [ ] Replace `ddl-auto=update` with versioned **Flyway** database migrations in production
- [ ] Move leaf image uploads from local ephemeral disk (`backend/uploads/`) to object storage (S3 / Cloudinary)
- [ ] Add multi-language agronomic responses and weather API integration
- [ ] Add automated frontend component/E2E Playwright tests to GitHub Actions CI

---

## License

Released under the MIT License.
