# AgriNexus AI

[![AgriNexus AI CI](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml/badge.svg)](https://github.com/Sumitrayka08/AgriNexus-AI/actions/workflows/ci.yml)

**Live demo:** https://agrinexus-ai-frontend.vercel.app (Backend API: https://backend-2-w4b0.onrender.com · AI Service: https://agrinexus-ai-service-rf6v.onrender.com — free-tier hosting: the first request can take about a minute to wake up)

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
        RuleEngine["72h Spray Window + Crop Rule Engine + Schemes"]
        LossAndPool["SHA-256 Loss PDF+QR (ZXing) + Booking Lock Marketplace"]
        RagEngine["Voice Intent Router (En/Hi/Te) + Jaccard RAG"]
    end

    subgraph AIService ["ai-services/ (FastAPI + PyTorch)"]
        FastAPI["FastAPI (/health, /model-info, /predict)"]
        MobileNet["MobileNetV2 (38 Disease Classes + Top-3 + Grad-CAM)"]
        Remedies["Disease Remedy Lookup & Threshold Check"]
    end

    subgraph Database ["database/ (MySQL 8.4 Prod / 8.0 Local & Docker)"]
        MySQL[("MySQL (Flyway V1-V7)")]
    end

    WeatherAPI["Open-Meteo Weather & Geocoding API"]
    ExternalLLM["Optional OpenAI-Compatible LLM API"]

    Client -->|HTTPS| UI
    UI --> Axios
    Axios -->|REST + Bearer JWT + Accept-Language| Security
    Security --> Controllers
    Controllers --> RuleEngine
    Controllers --> LossAndPool
    Controllers --> RagEngine
    Controllers --> MySQL
    RuleEngine -.->|7-Day & 72h Hourly Forecast| WeatherAPI
    Controllers -->|multipart/form-data POST /predict?gradcam=| FastAPI
    FastAPI --> MobileNet --> Remedies
    RagEngine -.->|If LLM_API_KEY set| ExternalLLM
```

---

## Tech Stack

| Layer | Technologies & Versions |
| :--- | :--- |
| **Frontend** | React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios `1.20`, Recharts `3.11`, `react-i18next`, `vite-plugin-pwa`, `qrcode`, Lucide React `1.52`, Vitest, Playwright + Axe, Oxlint |
| **Backend** | Java `17`, Spring Boot `4.1.1`, Spring Security (Stateless JWT + RBAC), Bucket4j `8.14`, Caffeine Cache, Flyway, Actuator, OpenPDF `1.3.43`, ZXing Core `3.5.3`, Spring Data JPA / Hibernate, JJWT `0.12.6`, Springdoc OpenAPI `3.2.1` |
| **AI Microservice** | Python `3.10+`, FastAPI `>=0.100`, Uvicorn `>=0.22`, PyTorch `>=2.0`, Torchvision `>=0.15` (MobileNetV2, 38 classes + Grad-CAM), Pillow, Pytest |
| **Database** | MySQL `8.4` on Aiven in production; MySQL `8.0` in Docker Compose and local development; schema managed by Flyway `V1`–`V7`; automatic H2 MySQL-mode dev fallback |
| **DevOps & CI/CD** | Docker & Docker Compose, GitHub Actions CI ([ci.yml](.github/workflows/ci.yml)), Render ([render.yaml](render.yaml)), Vercel ([frontend/vercel.json](frontend/vercel.json)), Local Runners ([scripts/run-local.ps1](scripts/run-local.ps1), [scripts/run-local.sh](scripts/run-local.sh)) |

---

## Features

- **Authentication & Role-Based Access Control**: Stateless JWT Bearer auth (`24h` expiry), BCrypt password hashing, **farmer-only public registration** (`POST /api/auth/register` ignores requested elevated/unknown roles, enforces `>= 8`-character passwords containing a letter and digit, and always creates `FARMER`), custom JSON `401`/`403` handlers, fail-fast `JWT_SECRET` startup validation (`>= 32` chars), Bucket4j IP rate limiting (`429` + `Retry-After`), request correlation IDs (`X-Request-Id` / MDC), and RBAC across `FARMER`, `EXPERT`, and `ADMIN`.
- **Multi-Language Support (`en` / `hi` / `te`) & Dark/Light Themes**: Native `react-i18next` Navbar switcher (`English`, `हिन्दी`, `తెలుగు`) persisted in `localStorage` (`agrinexus_lang`), Dark/Light theme toggle (`ThemeContext` respecting WCAG AA contrast), first-visit browser-locale detection banner, lazy-loaded Indic typography (`@fontsource/noto-sans-devanagari` & `@fontsource/noto-sans-telugu` synced to `<html lang>`), `Intl` localized dates/numbers (`en-IN`/`hi-IN`/`te-IN`), strict i18n parity audit (`951` audited keys via `node scripts/i18n-audit.mjs --strict-jsx`, CSV export in `docs/i18n-review.csv`), and backend localization (`Accept-Language` / `?lang=`) across crop recommendations, disease remedies, irrigation guidance, and validation errors. *Note: Diagnostic PDF exports (`GET /api/crop-image/{id}/report`) stay in English labels because OpenPDF's Helvetica renderer lacks Indic conjunct shaping; full Hindi & Telugu labels render on-screen.*
- **Browser Voice Input & Read-Aloud (`en-IN` / `hi-IN` / `te-IN`)**: Optional client-side Web Speech API (`SpeechRecognition` & `speechSynthesis`) integrated into AI Farm Bot, Farmer Queries, Expert Q&A Details, and Leaf Disease Scanner remedies with clear unsupported-browser states and zero audio uploaded to AgriNexus servers *(voice availability depends on browser/OS speech packs; Chromium-based browsers provide the broadest support)*.
- **Installable PWA, Offline Scan Queue & Phone QR Launch**: `vite-plugin-pwa` web manifest & Workbox service worker caching app shell and read-only GET endpoints (`/api/farms`, `/api/crops`, `/api/weather`, `/api/crop-image/history`, `/api/crop-image/crops` — `/api/auth`, `/api/admin`, `/api/ai/warmup` stay strictly `NetworkOnly` with no tokens cached), IndexedDB offline scan queue (`frontend/src/utils/offlineQueue.js`) with automatic upload when connectivity returns, and a local browser-generated **"Open on phone"** QR modal (`qrcode`).
- **Farmer Portal**:
  - Multi-farm management (with optional latitude/longitude coordinates) and seasonal 7-day Open-Meteo weather forecast cards
  - Crop lifecycle tracking (variety, season, sowing & expected harvest dates, status)
  - Soil test logs and weather-aware irrigation advice (`GET /api/irrigation/advice`)
  - Weather-aware **Crop Recommendation** engine driven by NPK, pH, live/manual weather, and cached agronomic rules
  - **Leaf Disease Scanner**: 5 MB JPG/PNG validator (extension + MIME + magic bytes + UUID storage) with on-load **AI warm-up chip** (`POST /api/ai/warmup`), optional **crop-aware filter** (`?crop=` across the 14 supported PlantVillage crops), concurrency-guarded 90s cold-start retry, sanitized `503` auto-retry banner, PyTorch MobileNetV2 primary prediction, **Top-3 confidence ranking**, low-confidence warning, **Grad-CAM visual heatmap overlay**, and post-scan **Was this correct? Yes/No feedback** (`POST /api/crop-image/{id}/feedback`)
  - **Filterable Detection History & PDF Export**: Paginated scan history with disease/crop/date filters, Recharts frequency & confidence charts, and downloadable **OpenPDF diagnostic reports** (`GET /api/crop-image/{id}/report`)
  - **Expert Q&A Tickets**: Paginated ticket submission and tracking (owner-isolated per farmer)
  - **AI Farm Assistant (RAG)**: Conversational assistant backed by MySQL `knowledge_chunks` Jaccard search with external LLM support and built-in fallback RAG mode
  - **Voice-First "Today" Hub, Low-Literacy Simple Mode & 72h Spray Window**: Large icon cards (`/farmer/today`) with `"Play today's brief"`, long-press read-aloud, persistent Simple Mode toggle, En/Hi/Te keyword voice router (`/farmer/voice`, optional Bhashini adapter off by default), unified GREEN/YELLOW/RED alert bell (`/farmer/alerts`), and Open-Meteo 72-hour spray timing guidance (`/farmer/spray-window`)
  - **Schemes, MSP & SHA-256 Crop Loss Verification**: State/district/crop eligibility matcher (`/farmer/schemes` with clearly marked `SAMPLE` templates & official links; empty MSP until admin entry), EXIF-stripped SHA-256 geo-tagged field loss reports (`/farmer/loss-report` + IndexedDB offline queue + OpenPDF & QR dossier), and public non-PII `/verify/<reportId>` integrity verification
  - **Equipment Rental Marketplace & Harvest Pooling**: Local tractor/harvester/drone rentals (`/farmer/equipment`) with server INR estimates, phone privacy until acceptance, pessimistic-lock double-booking prevention, 1–5 ratings, moderation (`/admin/moderation`), and `±3`-day proportional harvest truck pooling
- **Agriculture Expert Portal**: View paginated open/pending farmer tickets, inspect query context, and submit solutions (`EXPERT` / `ADMIN`).
- **Administrator Portal**: Manage paginated users with quick **Promote to Expert** / role-change confirmation dialogs (guarded against self-demotion and removing the last Admin), view Recharts analytics dashboards (`usersByRole`, `analysesPerDay`, `topDiseases`), review honest **Model Evaluation** agreement rates & optional held-out metrics (`python ai-services/evaluate.py` on `eval_data/<ClassName>/*.jpg`, documenting lab-vs-field lighting differences without fabricated metrics), curate RAG knowledge documents, and manage scheme draft import / explicit official-source verification & marketplace moderation (`ADMIN` only).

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
│   ├── app.py                 # FastAPI entrypoint (/, /health, /model-info, /predict)
│   ├── Dockerfile
│   ├── requirements.txt
│   └── .env.example
├── backend/                   # Spring Boot 4 REST API
│   ├── .mvn/                  # Maven wrapper config
│   ├── src/main/java/com/agrinexus/
│   │   ├── config/            # SecurityConfig, JwtAuthenticationFilter, ProdSafetyValidator, OpenApiConfig, DataSourceConfig, DataInitializer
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
│   ├── .env.example
│   └── .env.local.example
├── database/
│   ├── schema.sql             # MySQL 8.0+ reference DDL (13 tables)
│   └── seed-dev.sql           # Sample development seed data
├── docs/
│   ├── ai.md                  # Computer vision (Top-3 + Grad-CAM) & RAG architecture
│   ├── api.md                 # REST API endpoints & auth summary
│   ├── architecture.md        # System architecture details
│   ├── database.md            # Schema, ERD & Flyway production guidance
│   ├── deployment.md          # Render (backend + AI) & Vercel deployment guide
│   ├── DEPLOY-CHECKLIST.md    # Production verification & deployment checklist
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
│   ├── .env.example
│   └── .env.local.example
├── scripts/                   # Local runners, smoke tests & verification scripts
│   ├── run-local.ps1          # Windows one-command local launcher + smoke tests
│   ├── run-local.sh           # Linux/macOS local launcher
│   ├── smoke-test.ps1         # 7-step end-to-end API & RBAC smoke test
│   ├── stop-local.ps1         # Clean local service stopper
│   ├── verify-live.ps1        # Live production deployment checks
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

Real desktop and mobile screenshots captured via `scripts\capture-screenshots.ps1` across English, Hindi, and Telugu:

| Farmer Dashboard (English — Telangana 7-Day Weather) | Farmer Dashboard (Telugu — Noto Sans Telugu Typography) |
| :---: | :---: |
| ![Farmer Dashboard EN](docs/screenshots/farmer-dashboard-en.png) | ![Farmer Dashboard TE](docs/screenshots/farmer-dashboard-te.png) |

| Crop-Aware Leaf Scanner (Live Grad-CAM & Top-3) | Admin Model Evaluation & Farmer Agreement |
| :---: | :---: |
| ![Live Leaf Scanner Grad-CAM](docs/screenshots/live-scanner.png) | ![Admin Model Evaluation](docs/screenshots/admin-evaluation-en.png) |

Additional captures in [`docs/screenshots/`](docs/screenshots): [`farmer-dashboard-hi.png`](docs/screenshots/farmer-dashboard-hi.png) (Hindi desktop showcase), [`mobile-scanner-te.png`](docs/screenshots/mobile-scanner-te.png) (`390px` mobile Telugu), [`scanner-gradcam-en.png`](docs/screenshots/scanner-gradcam-en.png), and live production captures [`live-login.png`](docs/screenshots/live-login.png), [`live-register.png`](docs/screenshots/live-register.png), [`live-dashboard-en.png`](docs/screenshots/live-dashboard-en.png), [`live-dashboard-hi.png`](docs/screenshots/live-dashboard-hi.png), [`live-dashboard-te.png`](docs/screenshots/live-dashboard-te.png), [`live-scanner.png`](docs/screenshots/live-scanner.png), [`live-history.png`](docs/screenshots/live-history.png), [`live-today-en.png`](docs/screenshots/live-today-en.png), [`live-today-te.png`](docs/screenshots/live-today-te.png), [`live-spray-window.png`](docs/screenshots/live-spray-window.png), [`live-voice.png`](docs/screenshots/live-voice.png), [`live-schemes.png`](docs/screenshots/live-schemes.png), [`live-loss-report.png`](docs/screenshots/live-loss-report.png), and [`live-equipment.png`](docs/screenshots/live-equipment.png).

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
   - All local passwords and secrets live exclusively in git-ignored `backend\.env.local` and `frontend\.env.local` (templates at [`backend/.env.local.example`](backend/.env.local.example) and [`frontend/.env.local.example`](frontend/.env.local.example); verify ignore status with `git check-ignore backend\.env.local frontend\.env.local`).
   - Demo login emails (`farmer@agrinexus.com`, `expert@agrinexus.com`, `admin@agrinexus.com`) match the passwords in `backend\.env.local` (`FARMER_PASSWORD`, `EXPERT_PASSWORD`, `ADMIN_PASSWORD`). Never commit `.env.local` files or paste literal placeholder text as passwords.
3. **Switch between local MySQL and H2**:
   Edit `LOCAL_DB_MODE` in `backend\.env.local`:
   - `LOCAL_DB_MODE=auto` *(default)* — connects to `jdbc:mysql://localhost:3306/agrinexus_dev?createDatabaseIfNotExist=true&...` and automatically logs the exact MySQL error banner + falls back to in-memory H2 if MySQL fails.
   - `LOCAL_DB_MODE=mysql` — requires local MySQL and fails fast with the underlying JDBC exception if unreachable (data persists across restarts in `agrinexus_dev`).
   - `LOCAL_DB_MODE=h2` — starts immediately on in-memory H2 (`MODE=MySQL`) without attempting MySQL; `DevSampleDataSeeder` populates sample farms/crops/scans on startup.
4. **Verify or stop services**:
   - Run standalone smoke tests (7 end-to-end checks):
     ```powershell
     powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1
     ```
   - Stop all three local services cleanly:
     ```powershell
     powershell -ExecutionPolicy Bypass -File scripts\stop-local.ps1
     ```
   - Linux / macOS equivalent: [`./scripts/run-local.sh`](scripts/run-local.sh)

5. **Local URLs**:
   - **Frontend**: `http://localhost:5173`
   - **Backend Health / Actuator / Swagger UI**: `http://localhost:8080/api/health`, `http://localhost:8080/actuator/health`, `http://localhost:8080/swagger-ui.html`
   - **AI Service Health / Model Info**: `http://localhost:8000/health`, `http://localhost:8000/model-info`

### Troubleshooting

| Symptom | Root Cause | Fix |
| :--- | :--- | :--- |
| **"Unable to connect to AgriNexus server"** on login | Stale Vite instance before `frontend\.env.local` existed, missing `VITE_API_BASE_URL`, or Vite defaulting to production URL | `api.js` falls back to `http://localhost:8080/api` whenever `import.meta.env.DEV` is true and logs `[AgriNexus] Resolved API base URL` in DevTools console; re-run `.\scripts\run-local.ps1`. |
| **Frontend opened on `localhost:5174` instead of `5173`** | Port `5173` was already busy so Vite silently bumped the port (which fails CORS) | `vite.config.js` enforces `strictPort: true` on `5173`, and `run-local.ps1` runs `stop-local.ps1` to free `5173` before starting. |
| **CORS preflight `OPTIONS` blocked** | Origin mismatch (`http://127.0.0.1:5173` vs `http://localhost:5173`) | `dev` profile allows `http://localhost:5173`, `http://127.0.0.1:5173`, `http://localhost:3000`; `prod` reads exact `https://` origins from `CORS_ALLOWED_ORIGINS`. |
| **Data disappears after backend restart** | `LOCAL_DB_MODE=auto` fell back to in-memory H2 because MySQL credentials/server failed | Check the backend `WARN` banner for the exact MySQL error, set `DB_PASSWORD` + `LOCAL_DB_MODE=mysql` in `backend\.env.local`, and ensure Windows service `MySQL80` is running. |
| **`C:\WINDOWS\system32` / `ExecutionPolicy` / `uvicorn` not found / venv missing** | Script launched from system path, PS policy restricted, or global Python used instead of `ai-services\venv` | Launch via `powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1`; the scripts resolve `$PSScriptRoot` and invoke `ai-services\venv\Scripts\python.exe -m uvicorn`. |
| **429 rate-limit during local testing or Flyway SQL syntax failure on MySQL 8.0/8.4** | Low auth capacity (`5`/min) or `CREATE INDEX IF NOT EXISTS` in MySQL 8 | `dev` profile disables rate limiting (`RATE_LIMIT_ENABLED=false`) by default, and `V1__baseline_schema.sql` uses inline `INDEX` clauses compatible with MySQL 8.0, 8.4, and H2. |

### Option 2: Docker Compose

1. Copy the root environment template and fill in your local passwords and a 32+ character `JWT_SECRET`:
   ```bash
   cp .env.example .env
   ```
2. Build and start MySQL (`8.0`), AI Service, Spring Boot Backend, and React Frontend:
   ```bash
   docker compose up --build
   ```

See [`docs/development.md`](docs/development.md) for manual per-service commands, automated tests (`mvnw test`, `npm test`, `npm run test:e2e`, `pytest`), and API scripts in [`scripts/`](scripts/).

---

## Environment Variables

| Variable | Service | Required | Description |
| :--- | :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Backend | Yes (Prod) | Active Spring profile (`dev` with `ddl-auto=update` & H2 fallback, or `prod` with strict validation & `ddl-auto=validate`) |
| `DB_URL` | Backend | Yes (Prod) | JDBC MySQL URL (or `SPRING_DATASOURCE_URL`; `mysql://` URIs are auto-normalized by `DataSourceConfig`; `jdbc:h2:` is rejected in `prod`) |
| `DB_USERNAME` | Backend / MySQL | Yes (Prod) | MySQL username (or `SPRING_DATASOURCE_USERNAME`; defaults to `avnadmin` in `prod`, `root` in local example, `agrinexus` in Compose) |
| `DB_PASSWORD` | Backend / MySQL | Yes (Prod) | MySQL user password |
| `CORS_ALLOWED_ORIGINS` | Backend | No | Comma-separated exact origins only (defaults to `https://agrinexus-ai-frontend.vercel.app` in `prod` and `http://localhost:5173,http://127.0.0.1:5173,http://localhost:3000` in `dev`; wildcards `*`, empty items, or non-HTTPS origins fail `prod` startup) |
| `JWT_SECRET` | Backend | Yes | HMAC-SHA JWT signing secret (**must be at least 32 characters**; app fails fast if missing/short) |
| `AI_SERVICE_URL` | Backend | Yes (Prod) | Base URL of FastAPI microservice (defaults to `http://localhost:8000` in `dev`) |
| `ADMIN_PASSWORD` | Backend | Recommended | Initial password to seed `admin@agrinexus.com` once if absent; in `prod`, only the admin account is created |
| `EXPERT_PASSWORD` / `FARMER_PASSWORD` | Backend | No | Demo account passwords applied **only** in the `dev` profile or when `SEED_DEMO_USERS=true` (ignored in `prod` by default) |
| `SEED_DEMO_USERS` | Backend | No | Defaults to `false`; set `true` only if you intentionally want demo `EXPERT`/`FARMER` accounts and sample records seeded outside `dev` |
| `SWAGGER_ENABLED` | Backend | No | Controls `/swagger-ui/index.html` and `/v3/api-docs` exposure (disabled `false` by default in `prod`; enabled in `dev`) |
| `DEV_H2_FALLBACK_ENABLED` | Backend (`dev`) | No | Legacy boolean flag (`true` in `dev`, ignored in `prod`); use `LOCAL_DB_MODE=auto\|mysql\|h2` in `backend\.env.local` |
| `LOCAL_DB_MODE` | Backend (`dev`) | No | `auto` (try MySQL then H2 with `WARN` banner), `mysql` (fail loudly), or `h2` (direct H2); ignored in `prod` |
| `PORT` | Backend / AI | No | HTTP server port (`8080` backend default, `8000` local AI default; injected by Render) |
| `CONFIDENCE_THRESHOLD` | AI Service | No | Percentage below which `/predict` sets `low_confidence=true` (defaults to `60.0`) |
| `RATE_LIMIT_ENABLED` | Backend | No | Enables Bucket4j rate limiting on auth & AI endpoints (`true` by default; `false` in `dev`) |
| `RATE_LIMIT_AUTH_CAPACITY` / `REFILL_MINUTES` | Backend | No | Token bucket capacity (`5`) & refill interval (`1` min) for `/api/auth/login` & `/register` |
| `RATE_LIMIT_AI_CAPACITY` / `REFILL_MINUTES` | Backend | No | Token bucket capacity (`20`) & refill interval (`1` min) for `/api/crop-image/analyze` & `/api/assistant/chat` |
| `WEATHER_API_URL` / `WEATHER_GEOCODING_URL` | Backend | No | Open-Meteo forecast (`https://api.open-meteo.com`) & geocoding base URLs |
| `LLM_API_KEY` | Backend | No | Optional OpenAI-compatible API key; when empty, RAG uses built-in fallback mode |
| `LLM_API_URL` | Backend | No | Optional chat completions endpoint (defaults to OpenAI endpoint if `LLM_API_KEY` is set) |
| `LLM_MODEL` | Backend | No | Optional LLM model name (defaults to `gpt-3.5-turbo` if `LLM_API_KEY` is set) |
| `MYSQL_DATABASE` / `MYSQL_ROOT_PASSWORD` | MySQL (Docker) | Yes (Docker) | Initial MySQL DB (`agrinexus_db`) & root password for Docker Compose |
| `VITE_API_BASE_URL` | Frontend | Yes (Prod) | Public backend API base URL ending with `/api` baked into Vite bundle (e.g. `http://localhost:8080/api` locally) |

---

## API Overview & Swagger

Interactive OpenAPI 3 documentation with JWT **Authorize (`bearerAuth`)** support is exposed directly by the Spring Boot backend in `dev` (and disabled by default in `prod` unless `SWAGGER_ENABLED=true`):

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI Spec**: `http://localhost:8080/v3/api-docs`
- **Public Health Check**: `GET /api/health` → `{"status":"UP"}`

Core endpoint groups (full reference in [`docs/api.md`](docs/api.md), with `page`/`size`/`sort` pagination across list endpoints):
- **Health, Ops & Auth (`/api/health`, `/actuator/health`, `/api/auth`)**: `POST /register`, `POST /login`, `GET /me`
- **Farmer, Land & Weather (`/api/farmer/profile`, `/api/farms`, `/api/crops`, `/api/soil`, `/api/irrigation`, `/api/irrigation/advice`, `/api/weather?farmId=`)**: Authenticated CRUD, weather forecasts & farm isolation
- **AI Modules (`/api/recommendations`, `/api/crop-image/crops`, `/api/crop-image/analyze?gradcam=&crop=`, `/api/crop-image/{id}/feedback`, `/api/crop-image/history`, `/api/crop-image/history/summary`, `/api/crop-image/{id}/report`, `/api/assistant/chat`, `/api/assistant/conversations`)**
- **Expert Q&A (`/api/expert/queries`)**: Farmers submit (`POST /`) and read their own (`GET /my`, `GET /{id}`); `EXPERT`/`ADMIN` manage paginated tickets and respond
- **Admin (`/api/admin/users`, `/api/admin/analytics`, `/api/admin/model-evaluation`, `/api/admin/knowledge`)**: Strictly restricted to `ROLE_ADMIN`

---

## Deployment Guide

### 1. Backend & AI Service on Render ([`render.yaml`](render.yaml))
1. Connect the `AgriNexus-AI` repository to Render (via **Blueprint** using root `render.yaml`, or two separate Web Services on branch `main`):
   - **Backend Service (`agrinexus-backend`)**:
     - **Runtime**: `Docker` | **Root Directory**: `backend` | **Dockerfile Path**: `./Dockerfile`
     - **Health Check Path**: `/api/health`
     - **Build Filter**: `backend/**`
     - **Required Environment Variables**: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL` (or `SPRING_DATASOURCE_URL`), `DB_USERNAME` (or `SPRING_DATASOURCE_USERNAME`), `DB_PASSWORD`, `JWT_SECRET` (min 32 chars), `ADMIN_PASSWORD`, `AI_SERVICE_URL`, `CORS_ALLOWED_ORIGINS` (exact `https://` Vercel origin, no wildcard `*`, no trailing slash). *(Hibernate `ddl-auto` defaults to `validate` in `prod`, and Swagger is disabled unless `SWAGGER_ENABLED=true`.)*
   - **AI Service (`agrinexus-ai-service`)**:
     - **Runtime**: `Python 3` | **Root Directory**: `ai-services`
     - **Build Command**: `pip install --no-cache-dir torch torchvision --index-url https://download.pytorch.org/whl/cpu && pip install --no-cache-dir -r requirements.txt`
     - **Start Command**: `uvicorn app:app --host 0.0.0.0 --port $PORT`
     - **Health Check Path**: `/health` | **Build Filter**: `ai-services/**`

### 2. Frontend on Vercel ([`frontend/vercel.json`](frontend/vercel.json))
1. Connect the `AgriNexus-AI` GitHub repository in Vercel (**Settings → Git**).
2. Set **Root Directory** to `frontend`.
3. Confirm Framework Preset `Vite`, Build Command `npm run build`, Output Directory `dist` (configured in `frontend/vercel.json` along with SPA rewrites).
4. Add Environment Variable `VITE_API_BASE_URL=https://<your-render-backend>.onrender.com/api` and redeploy.
5. Configure `CORS_ALLOWED_ORIGINS` on the Render backend to the exact deployed `https://` Vercel origin (for example `https://agrinexus-ai-frontend.vercel.app`, or comma-separated exact HTTPS origins if multiple). Never use wildcards (`*`) or trailing slashes (`/`), as Spring Security uses credentialed requests and rejects wildcards at startup in `prod`.

Verify the live deployment at any time with [`scripts/verify-live.ps1`](scripts/verify-live.ps1) or [`scripts/verify-live-full.ps1`](scripts/verify-live-full.ps1), and review [`docs/DEPLOY-CHECKLIST.md`](docs/DEPLOY-CHECKLIST.md) before demo day.

---

## Documentation

- [System Architecture](docs/architecture.md)
- [Database Schema & Migrations](docs/database.md)
- [REST API Reference](docs/api.md)
- [AI & ML Subsystems](docs/ai.md)
- [Voice Privacy & Bhashini Guide](docs/VOICE.md)
- [Schemes & MSP Data Entry Guide](docs/DATA-ENTRY.md)
- [Draft Verified Central Schemes Reference (`DRAFT_UNVERIFIED`)](docs/DATA-DRAFTS/schemes-draft.json)
- [Manual Rollback SQL (`V5`–`V7`)](docs/rollback/V5-V7-rollback.sql)
- [Honest Limitations & Disclaimers](docs/LIMITATIONS.md)
- [Development & Testing Guide](docs/development.md)
- [Production Deployment Guide](docs/deployment.md)
- [Production Deployment Checklist](docs/DEPLOY-CHECKLIST.md)
- [TEJAS Expo 30-Second Demo Script](docs/DEMO.md)
- [TEJAS Live 60–90s Walkthrough Script](docs/WALKTHROUGH.md)
- [TEJAS Expo Submission Pack](docs/SUBMISSION.md)
- [TEJAS Expo Technical Abstract](docs/TEJAS-ABSTRACT.md)
- [TEJAS Expo Poster Blueprint](docs/POSTER.md)
- [Tejas Merge & Migration Rollback Plan](docs/MERGE-PLAN.md)
- [Automated Quality & Verification Report](docs/TEST-REPORT.md)
- [Verified Links Sheet](docs/LINKS.md)
- [Resume & Portfolio Metrics Sheet](docs/RESUME-BULLETS.md)
- [Tejas Chained Phase Verification Reports](docs/PHASE-REPORTS.md)
- [Live Launch Final Report](docs/FINAL-REPORT.md)

---

## Roadmap

- [x] Replace `ddl-auto=update` with versioned **Flyway** database migrations (`V1`–`V7`), `ddl-auto=validate`, and fail-fast production safety checks
- [x] Add Open-Meteo 7-day weather integration feeding crop recommendations and irrigation advice
- [x] Add multi-language (`en`, `hi`, `te`) frontend UI (`react-i18next`) + localized agronomic backend responses
- [x] Add Top-3 predictions, Grad-CAM visual heatmaps, filterable disease history charts (`Recharts`), and OpenPDF diagnostic reports
- [x] Add Bucket4j rate limiting, Caffeine caching, Swagger/OpenAPI docs, Vitest/Playwright/pytest CI workflows, and one-command local launchers
- [x] Add crop-aware scanner (`?crop=` filter, farmer feedback) with an honest Model Evaluation page (`evaluate.py`)
- [x] Add voice input and read-aloud support in English (`en-IN`), Hindi (`hi-IN`), and Telugu (`te-IN`) via Web Speech API
- [x] Make AgriNexus AI an installable phone app (PWA) with an offline scan queue and QR phone launcher
- [x] Add Voice-First "Today" Hub (`/farmer/today`), Low-Literacy Simple Mode, 72h Spray Window, & Unified Alerts (Phase G)
- [x] Add Government Schemes & MSP Eligibility Matcher, EXIF-stripped SHA-256 Loss Reports, OpenPDF+QR Dossiers, & Public `/verify/<reportId>` Proof (Phase H)
- [x] Add P2P Equipment Rental Marketplace (phone privacy gating, pessimistic-lock double-booking prevention, ratings, admin moderation) & `±3`-day Harvest Truck Pooling (Phase I)
- [x] Add live UI screenshots under `docs/screenshots/` (`scripts\capture-screenshots.ps1` and live Playwright captures)
- [ ] Move leaf image uploads from local ephemeral disk (`backend/uploads/`) to object storage (S3 / Cloudinary)

---

## License

Released under the [MIT License](LICENSE).
