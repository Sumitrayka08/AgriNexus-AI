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
        Security["Spring Security + JJWT 0.12.6 + Bucket4j + MDC"]
        Controllers["REST Controllers + Actuator + OpenAPI (/api/**)"]
        RuleEngine["Weather-Aware Agronomic Rule Engine + Caffeine"]
        RagEngine["Jaccard Vector Search + LLM / Fallback RAG"]
        UploadGuard["5 MB JPG/PNG Magic-Byte Validator + OpenPDF"]
    end

    subgraph AIService ["ai-services/ (FastAPI + PyTorch)"]
        FastAPI["FastAPI (/health, /model-info, /predict)"]
        MobileNet["MobileNetV2 (38 Disease Classes + Top-3 + Grad-CAM)"]
        Remedies["Disease Remedy Lookup & Threshold Check"]
    end

    subgraph Database ["database/ (MySQL 8.0 / H2 Dev Fallback)"]
        MySQL[("agrinexus_db (Flyway V1-V3, 13 Tables)")]
    end

    WeatherAPI["Open-Meteo Weather & Geocoding API"]
    ExternalLLM["Optional OpenAI-Compatible LLM API"]

    Client -->|HTTPS| UI
    UI --> Axios
    Axios -->|REST + Bearer JWT + Accept-Language| Security
    Security --> Controllers
    Controllers --> RuleEngine
    Controllers --> RagEngine
    Controllers --> UploadGuard
    Controllers --> MySQL
    RuleEngine -.->|7-Day Forecast & Geocode| WeatherAPI
    UploadGuard -->|multipart/form-data POST /predict?gradcam=| FastAPI
    FastAPI --> MobileNet --> Remedies
    RagEngine -.->|If LLM_API_KEY set| ExternalLLM
```

---

## Tech Stack

| Layer | Technologies & Versions |
| :--- | :--- |
| **Frontend** | React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios `1.20`, Recharts `3.8`, `react-i18next`, Lucide React `1.52`, Vitest, Playwright, Oxlint |
| **Backend** | Java `17`, Spring Boot `4.1.1`, Spring Security (Stateless JWT + RBAC), Bucket4j `8.14`, Caffeine Cache, Flyway, Actuator, OpenPDF `1.3.43`, Spring Data JPA / Hibernate, JJWT `0.12.6`, Springdoc OpenAPI `3.2.1` |
| **AI Microservice** | Python `3.10+`, FastAPI `>=0.100`, Uvicorn `>=0.22`, PyTorch `>=2.0`, Torchvision `>=0.15` (MobileNetV2, 38 classes + Grad-CAM), Pillow, Pytest |
| **Database** | MySQL `8.0` (`agrinexus_db` managed by Flyway `V1`–`V3`; automatic H2 MySQL-mode dev fallback) |
| **DevOps & CI/CD** | Docker & Docker Compose, GitHub Actions CI ([ci.yml](.github/workflows/ci.yml)), Render ([render.yaml](render.yaml)), Vercel ([frontend/vercel.json](frontend/vercel.json)), Local Runners ([scripts/run-local.ps1](scripts/run-local.ps1), [scripts/run-local.sh](scripts/run-local.sh)) |

---

## Features

- **Authentication & Role-Based Access Control**: Stateless JWT Bearer auth (`24h` expiry), BCrypt password hashing, custom JSON `401`/`403` handlers, fail-fast `JWT_SECRET` startup validation (`>= 32` chars), Bucket4j IP rate limiting (`429` + `Retry-After`), request correlation IDs (`X-Request-Id` / MDC), and RBAC across `FARMER`, `EXPERT`, and `ADMIN`.
- **Multi-Language Support (`en` / `hi` / `te`)**: `react-i18next` Navbar language switcher persisted in `localStorage` (`agrinexus_lang`) paired with backend localization (`Accept-Language` / `?lang=`) for crop recommendations, disease remedies, and irrigation guidance.
- **Farmer Portal**:
  - Multi-farm management (with optional latitude/longitude coordinates) and seasonal 7-day Open-Meteo weather forecast cards
  - Crop lifecycle tracking (variety, season, sowing & expected harvest dates, status)
  - Soil test logs and weather-aware irrigation advice (`GET /api/irrigation/advice`)
  - Weather-aware **Crop Recommendation** engine driven by NPK, pH, live/manual weather, and cached agronomic rules
  - **Leaf Disease Scanner**: 5 MB JPG/PNG validator (extension + MIME + magic bytes + UUID storage) calling PyTorch MobileNetV2 for primary prediction, **Top-3 confidence ranking**, low-confidence warning, and **Grad-CAM visual heatmap overlay**
  - **Filterable Detection History & PDF Export**: Paginated scan history with disease/crop/date filters, Recharts frequency & confidence charts, and downloadable **OpenPDF diagnostic reports** (`GET /api/crop-image/{id}/report`)
  - **Expert Q&A Tickets**: Paginated ticket submission and tracking (owner-isolated per farmer)
  - **AI Farm Assistant (RAG)**: Conversational assistant backed by MySQL `knowledge_chunks` Jaccard search with external LLM support and built-in fallback RAG mode
- **Agriculture Expert Portal**: View paginated open/pending farmer tickets, inspect query context, and submit solutions (`EXPERT` / `ADMIN`).
- **Administrator Portal**: Manage paginated users/roles, view Recharts analytics dashboards (`usersByRole`, `analysesPerDay`, `topDiseases`), and curate RAG knowledge documents (`ADMIN` only).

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

| **Farmer Dashboard & Weather Card** | _Placeholder: `docs/images/farmer-dashboard.png`_ |
| **Leaf Scanner with Top-3 & Grad-CAM** | _Placeholder: `docs/images/leaf-scanner-gradcam.png`_ |
| **Disease History Charts & PDF Export** | _Placeholder: `docs/images/history-charts-pdf.png`_ |
| **RAG AI Farming Assistant** | _Placeholder: `docs/images/rag-assistant.png`_ |
| **Expert Q&A Portal** | _Placeholder: `docs/images/expert-portal.png`_ |
| **Admin Analytics & Knowledge Base** | _Placeholder: `docs/images/admin-dashboard.png`_ |

---

## Local Setup

### Option 1: One-Command Local Launch (Recommended — Windows / Linux / macOS, No Docker Required)

Prerequisites: **Java 17+**, **Node.js 20+**, **Python 3.10+**.

1. Copy the local environment templates (keep `.env.local` untracked):
   ```powershell
   Copy-Item backend\.env.local.example backend\.env.local
   Copy-Item frontend\.env.local.example frontend\.env.local
   ```
   Edit `backend\.env.local` to set your local `JWT_SECRET` (min 32 chars) and optional MySQL password + demo seed passwords (`ADMIN_PASSWORD`, `EXPERT_PASSWORD`, `FARMER_PASSWORD`). If local MySQL is unavailable and `DEV_H2_FALLBACK_ENABLED=true`, the `dev` profile automatically falls back to an in-memory H2 MySQL-compatible database and seeds sample farms/crops/scans via `DevSampleDataSeeder`.
2. Start all three services in separate terminals:
   - **Windows PowerShell**:
     ```powershell
     .\scripts\run-local.ps1
     ```
   - **Linux / macOS**:
     ```bash
     ./scripts/run-local.sh
     ```
3. Open the local URLs:
   - **Frontend**: `http://localhost:5173`
   - **Backend Health / Actuator / Swagger UI**: `http://localhost:8080/api/health`, `http://localhost:8080/actuator/health`, `http://localhost:8080/swagger-ui/index.html`
   - **AI Service Health / Model Info**: `http://localhost:8000/health`, `http://localhost:8000/model-info`

### Option 2: Docker Compose

1. Copy the root environment template and fill in your local passwords and a 32+ character `JWT_SECRET`:
   ```bash
   cp .env.example .env
   ```
2. Build and start MySQL, AI Service, Spring Boot Backend, and React Frontend:
   ```bash
   docker compose up --build
   ```

See [`docs/development.md`](docs/development.md) for manual per-service commands, automated tests (`mvnw test`, `npm test`, `npm run test:e2e`, `pytest`), and API scripts in [`scripts/`](scripts/).

---

## Environment Variables

| Variable | Service | Required | Description |
| :--- | :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Backend | No | Active Spring profile (`dev` with `ddl-auto=update` & H2 fallback, or `prod` with `ddl-auto=validate`) |
| `DB_URL` | Backend | Yes (Prod) | JDBC MySQL URL (or `mysql://` URI auto-normalized by `DataSourceConfig`) |
| `DB_USERNAME` | Backend / MySQL | Yes (Prod) | MySQL username (`avnadmin` in `prod`, `root` in local example, `agrinexus` in Compose) |
| `DB_PASSWORD` | Backend / MySQL | Yes (Prod) | MySQL user password |
| `DEV_H2_FALLBACK_ENABLED` | Backend (`dev`) | No | Defaults to `true` in `dev`; switches to in-memory H2 MySQL mode if MySQL cannot be reached |
| `JWT_SECRET` | Backend | Yes | HMAC-SHA JWT signing secret (**must be at least 32 characters**; app fails fast if missing/short) |
| `PORT` | Backend / AI | No | HTTP server port (`8080` backend default, `8000` local AI default; injected by Render) |
| `AI_SERVICE_URL` | Backend | No | Base URL of FastAPI microservice (defaults to `http://localhost:8000` in `dev`) |
| `CONFIDENCE_THRESHOLD` | AI Service | No | Percentage below which `/predict` sets `low_confidence=true` (defaults to `60.0`) |
| `RATE_LIMIT_ENABLED` | Backend | No | Enables Bucket4j rate limiting on auth & AI endpoints (`true` by default) |
| `RATE_LIMIT_AUTH_CAPACITY` / `REFILL_MINUTES` | Backend | No | Token bucket capacity (`5`) & refill interval (`1` min) for `/api/auth/login` & `/register` |
| `RATE_LIMIT_AI_CAPACITY` / `REFILL_MINUTES` | Backend | No | Token bucket capacity (`20`) & refill interval (`1` min) for `/api/crop-image/analyze` & `/api/assistant/chat` |
| `WEATHER_API_URL` / `WEATHER_GEOCODING_URL` | Backend | No | Open-Meteo forecast (`https://api.open-meteo.com`) & geocoding base URLs |
| `LLM_API_KEY` | Backend | No | Optional OpenAI-compatible API key; when empty, RAG uses built-in fallback mode |
| `LLM_API_URL` | Backend | No | Optional chat completions endpoint (defaults to OpenAI endpoint if `LLM_API_KEY` is set) |
| `LLM_MODEL` | Backend | No | Optional LLM model name (defaults to `gpt-3.5-turbo` if `LLM_API_KEY` is set) |
| `ADMIN_PASSWORD` / `EXPERT_PASSWORD` / `FARMER_PASSWORD` | Backend | No | Optional initial seed passwords for demo accounts (skipped with warning if unset) |
| `MYSQL_DATABASE` / `MYSQL_ROOT_PASSWORD` | MySQL (Docker) | Yes (Docker) | Initial MySQL DB (`agrinexus_db`) & root password for Docker Compose |
| `VITE_API_BASE_URL` | Frontend | Yes (Prod) | Public backend API base URL baked into Vite bundle (e.g. `http://localhost:8080/api`) |

---

## API Overview & Swagger

Interactive OpenAPI 3 documentation with JWT **Authorize (`bearerAuth`)** support is exposed directly by the Spring Boot backend:

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html` (or `<backend-url>/swagger-ui/index.html`)
- **OpenAPI Spec**: `http://localhost:8080/v3/api-docs`
- **Public Health Check**: `GET /api/health` → `{"status":"UP"}`

Core endpoint groups (full reference in [`docs/api.md`](docs/api.md), with `page`/`size`/`sort` pagination across list endpoints):
- **Health, Ops & Auth (`/api/health`, `/actuator/health`, `/api/auth`)**: `POST /register`, `POST /login`, `GET /me`
- **Farmer, Land & Weather (`/api/farmer/profile`, `/api/farms`, `/api/crops`, `/api/soil`, `/api/irrigation`, `/api/irrigation/advice`, `/api/weather?farmId=`)**: Authenticated CRUD, weather forecasts & farm isolation
- **AI Modules (`/api/recommendations`, `/api/crop-image/analyze?gradcam=`, `/api/crop-image/history`, `/api/crop-image/history/summary`, `/api/crop-image/{id}/report`, `/api/assistant/chat`, `/api/assistant/conversations`)**
- **Expert Q&A (`/api/expert/queries`)**: Farmers submit (`POST /`) and read their own (`GET /my`, `GET /{id}`); `EXPERT`/`ADMIN` manage paginated tickets and respond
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

- [x] Replace `ddl-auto=update` with versioned **Flyway** database migrations (`V1`–`V3`) and `ddl-auto=validate` in production
- [x] Add multi-language (`en`, `hi`, `te`) frontend UI + localized agronomic backend responses and Open-Meteo weather integration
- [x] Add Top-3 predictions, Grad-CAM visual heatmaps, filterable disease history charts, and OpenPDF diagnostic exports
- [x] Add automated Vitest component tests, Playwright E2E tests, and pytest AI tests to GitHub Actions CI
- [ ] Move leaf image uploads from local ephemeral disk (`backend/uploads/`) to object storage (S3 / Cloudinary)

---

## License

Released under the MIT License.
