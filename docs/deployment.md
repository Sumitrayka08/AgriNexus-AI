# AgriNexus AI - Production Deployment Reference

This document lists the **exact** Render service settings and environment variable **names** for the Spring Boot backend and Python AI microservice, plus the Vercel configuration for the React + Vite frontend. Never store or commit secret values in documentation or Git.

---

## 1. Spring Boot Backend (`backend/` on Render)

- **Runtime**: Docker (`rootDir: backend`, `dockerfilePath: ./Dockerfile`)
- **Health Check Path**: `/api/health`
- **Active Profile Requirement**: `SPRING_PROFILES_ACTIVE=prod`

### Render Environment Variable Names

| Category | Variable Name | Required | Notes |
| :--- | :--- | :--- | :--- |
| **Spring Profile & Server** | `SPRING_PROFILES_ACTIVE=prod` | Yes | Activates `application-prod.properties`, enables rate limiting, disables Swagger UI/OpenAPI JSON, ignores `agrinexus.dev.*` H2 fallback, and skips demo expert/farmer user creation. |
| **Server Port** | `PORT` | Platform-managed | Injected by Render (backend falls back to `8080`). |
| **Database Connection** | `DB_URL` | Yes | Production MySQL JDBC URL (`jdbc:mysql://...`; `jdbc:h2:` URLs are rejected in `prod`). Also accepts `SPRING_DATASOURCE_URL` or `DATABASE_URL`. |
| **Database Auth** | `DB_USERNAME` | Yes | Production database username (or `SPRING_DATASOURCE_USERNAME`; defaults to `avnadmin` in `application-prod.properties`). |
| **Database Auth** | `DB_PASSWORD` | Yes | Production database password (or `SPRING_DATASOURCE_PASSWORD`). |
| **Schema Validation** | `SPRING_JPA_HIBERNATE_DDL_AUTO` | No | Defaults to `validate`; `create` and `create-drop` fail startup in `prod`. |
| **JWT Signing** | `JWT_SECRET` | Yes | HMAC-SHA secret key (must be at least 32 characters; fail-fast enforced). |
| **CORS Origins** | `CORS_ALLOWED_ORIGINS` | No | Comma-separated exact `https://` frontend origin(s), no wildcard `*`, no trailing slash; defaults to `https://agrinexus-ai-frontend.vercel.app`. Empty entries, non-HTTPS origins, or `*` wildcards fail startup in `prod`. |
| **AI Microservice URL** | `AI_SERVICE_URL` | Yes | Public URL of the deployed Render Python AI service. |
| **Admin Bootstrap** | `ADMIN_PASSWORD` | Recommended | Seeds `admin@agrinexus.com` once if missing (only admin is created in `prod`); skipped with a startup warning if omitted. |
| **Demo Seeding Override** | `SEED_DEMO_USERS` | No | Leave unset in production; set `true` only if intentionally seeding demo `EXPERT`/`FARMER` accounts and sample records. |
| **Demo Credentials** | `EXPERT_PASSWORD`, `FARMER_PASSWORD` | No | Ignored in `prod` unless `SEED_DEMO_USERS=true`. |
| **OpenAPI / Swagger UI** | `SWAGGER_ENABLED` | No | Disabled (`false`) by default in `prod`; set `true` only if temporary API docs exposure is needed. |
| **Rate Limiting (Bucket4j)** | `RATE_LIMIT_ENABLED` | No | Enabled (`true`) by default in `prod`. |
| **Rate Limit Tuning** | `RATE_LIMIT_AUTH_CAPACITY`, `RATE_LIMIT_AUTH_REFILL_MINUTES`, `RATE_LIMIT_AI_CAPACITY`, `RATE_LIMIT_AI_REFILL_MINUTES` | No | Defaults (`5`/1m auth, `20`/1m AI) apply when unset. |
| **External LLM (Optional)** | `LLM_API_KEY`, `LLM_API_URL`, `LLM_MODEL` | No | Leave `LLM_API_KEY` empty to run built-in deterministic RAG fallback mode. |
| **Open-Meteo Overrides** | `WEATHER_API_URL`, `WEATHER_GEOCODING_URL` | No | Optional overrides for Open-Meteo endpoints. |

---

## 2. Python AI Microservice (`ai-services/` on Render)

- **Runtime**: Python 3 (`rootDir: ai-services`)
- **Build Command**: `pip install --no-cache-dir torch torchvision --index-url https://download.pytorch.org/whl/cpu && pip install --no-cache-dir -r requirements.txt`
- **Start Command**: `uvicorn app:app --host 0.0.0.0 --port $PORT`
- **Health Check Path**: `/health`

### Render Environment Variable Names

| Variable Name | Required | Notes |
| :--- | :--- | :--- |
| `PORT` | Platform-managed | Injected by Render for Uvicorn socket binding. |
| `CONFIDENCE_THRESHOLD` | No | Percentage threshold below which `/predict` sets `low_confidence=true` (defaults to `60.0`). |

---

## 3. React + Vite Frontend (`frontend/` on Vercel)

- **Root Directory**: `frontend`
- **Framework Preset**: `Vite`
- **Build Command**: `npm run build`
- **Output Directory**: `dist`
- **SPA Routing**: Handled by [`frontend/vercel.json`](../frontend/vercel.json) rewrite rule (`/(.*)` → `/index.html`)

### Vercel Environment Variable Name

| Variable Name | Required | Notes |
| :--- | :--- | :--- |
| `VITE_API_BASE_URL` | Yes | Public Render backend API base URL ending with `/api` (must be set for Production builds; never store secrets in `VITE_*` variables). |
