# AgriNexus AI

[![AgriNexus AI CI](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml/badge.svg)](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml)

**Live demo:** https://agrinexus-ai-frontend.vercel.app (free-tier hosting: the first request can take about a minute to wake up)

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

    subgraph Database ["database/ (MySQL 8.x / H2 Dev Fallback)"]
        MySQL[("MySQL (Flyway V1-V3, 13 Tables)")]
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
| **Database** | MySQL `8.4` on Aiven in production, MySQL `8.0` in Docker Compose and local development; schema managed by Flyway `V1`–`V3`; automatic H2 MySQL-mode dev fallback |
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
│   ├── schema.sql             # MySQL 8.0+ reference DDL (13 tables)
│   └── seed-dev.sql           # Sample development seed data
├── docs/
│   ├── ai.md                  # Computer vision (Top-3 + Grad-CAM) & RAG architecture
│   ├── api.md                 # REST API endpoints & auth summary
│   ├── architecture.md        # System architecture details
│   ├── database.md            # Schema, ERD & Flyway production guidance
│   ├── deployment.md          # Render (backend + AI) & Vercel deployment guide
│   ├── DEPLOY-CHECKLIST.md    # Step-by-step production deployment checklist
│   └── development.md         # Detailed local dev & testing guide
├── frontend/                  # React 19 + Vite SPA
│   ├── e2e/                   # Playwright E2E specs & leaf fixtures
│   ├── src/
│   │   ├── components/        # Navbar, Sidebar, ProtectedRoute, Alert, StatCard
│   │   ├── context/           # AuthContext
│   │   ├── i18n/              # react-i18next translations (en, hi, te)
│   │   ├── pages/             # Auth, Farmer, Expert, and Admin portals
│   │   └── services/          # Axios client + 11 domain API modules
│   ├── Dockerfile             # Multi-stage Vite + Nginx build
│   ├── nginx.conf             # SPA fallback routing
│   ├── vercel.json            # Vercel build & SPA rewrites
│   ├── package.json
│   └── .env.example
├── scripts/                   # Local runners, smoke tests & verification scripts
│   ├── run-local.ps1          # Windows one-command local launcher + smoke tests
│   ├── run-local.sh           # Linux/macOS local launcher
│   ├── smoke-test.ps1         # 7-step end-to-end API & RBAC smoke test
│   ├── stop-local.ps1         # Clean local service stopper
│   ├── verify-live.ps1        # Production checks against deployed URLs
│   ├── test_security.py
│   └── test_user_flow.py
├── .env.example               # Root template for Docker Compose & local dev
├── .gitattributes
├── .gitignore
├── LICENSE                    # MIT License (2026 Sumit Rayka)
├── docker-compose.yml         # Full-stack local orchestration with healthchecks
├── render.yaml                # Unified Render Blueprint (backend + ai-services)
└── README.md
```

---

## Screenshots

Screenshots coming soon — real captures will be added under `docs/screenshots/` for the Farmer Dashboard (with 7-day weather card), Leaf Disease Scanner (Top-3 predictions & Grad-CAM heatmap), Disease History charts & PDF export, RAG AI Assistant, Expert Q&A Portal, and Admin Analytics.

---

## Run Locally

### Option 1: One-Command Local Launch (Recommended — Windows PowerShell 5.1, No Docker Required)

Prerequisites: **Java 17+**, **Node.js 20+ (with npm)**, and **Python 3.10+**.

1. **Start everything in one command** (works from any working directory or via double-click):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1
   ```
   On first run, `run-local.ps1`:
   - Verifies Java 17+, Node, npm, and Python are installed.
   - Creates `ai-services\venv` (installs `requirements.txt` if missing) and installs `frontend\node_modules` if missing.
   - Creates git-ignored [`frontend/.env.local`](frontend/.env.local.example) (`VITE_API_BASE_URL=http://localhost:8080/api`) and [`backend/.env.local`](backend/.env.local.example) with a freshly generated 48-character `JWT_SECRET` and random local demo passwords for `ADMIN_PASSWORD`, `EXPERT_PASSWORD`, and `FARMER_PASSWORD`.
   - Prompts **once** (masked) for your local MySQL `root` password. Press **Enter** cleanly with no password to configure `LOCAL_DB_MODE=h2`, or enter your password to configure `LOCAL_DB_MODE=auto` (auto-creates `agrinexus_dev` in MySQL if accessible, or logs a clear `WARN` banner and falls back to H2).
   - Frees ports `8000`, `8080`, and `5173`, launches AI (`:8000`), Spring Boot (`:8080`), and Vite (`:5173`) in three persistent `-NoExit` PowerShell windows, waits for health checks, runs `scripts\smoke-test.ps1`, and opens `http://localhost:5173`.
2. **Where local credentials live (`.env.local` handling)**:
   - All local passwords and secrets live exclusively in git-ignored `backend\.env.local` and `frontend\.env.local` (templates at `backend\.env.local.example` and `frontend\.env.local.example`; verify ignore status with `git check-ignore backend\.env.local frontend\.env.local`).
   - Demo login emails (`farmer@agrinexus.com`, `expert@agrinexus.com`, `admin@agrinexus.com`) match the passwords in `backend\.env.local` (`FARMER_PASSWORD`, `EXPERT_PASSWORD`, `ADMIN_PASSWORD`). Never commit `.env.local` files or paste literal
