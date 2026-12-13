# AgriNexus AI — Production Deployment Checklist

This checklist tracks deployment settings and **environment variable names only** (never record passwords, secrets, or tokens in files or Git).

---

## 1. Spring Boot Backend (Render — Docker)

- **Repository**: `Sumitrayka08/AgriNexus-AI` (branch `main`)
- **Root Directory**: `backend`
- **Dockerfile Path**: `./Dockerfile`
- **Health Check Path**: `/api/health`

### Required & Recommended Environment Variable Names

- `SPRING_PROFILES_ACTIVE` (must be `prod`)
- `DB_URL` (or `SPRING_DATASOURCE_URL`: production MySQL 8.4 JDBC URL starting with `jdbc:mysql://`; `jdbc:h2:` fails startup in `prod`)
- `DB_USERNAME` (or `SPRING_DATASOURCE_USERNAME`)
- `DB_PASSWORD` (or `SPRING_DATASOURCE_PASSWORD`)
- `JWT_SECRET` (at least 32 characters; fail-fast enforced)
- `AI_SERVICE_URL` (deployed Python AI service base URL, no trailing slash)
- `CORS_ALLOWED_ORIGINS` (comma-separated exact `https://` frontend origin(s), e.g. `https://agrinexus-ai-frontend.vercel.app`; no `*`, no non-HTTPS, no trailing slash, no empty items)
- `ADMIN_PASSWORD` (seeds `admin@agrinexus.com` once if absent; in `prod` only the admin account is created; never use old demo passwords)

### Optional Backend Environment Variable Names

- `SPRING_JPA_HIBERNATE_DDL_AUTO` (defaults to `validate` in `prod`; `create` / `create-drop` fail startup)
- `SWAGGER_ENABLED` (defaults to `false` in `prod`)
- `RATE_LIMIT_ENABLED` (defaults to `true` in `prod`)
- `RATE_LIMIT_AUTH_CAPACITY`, `RATE_LIMIT_AUTH_REFILL_MINUTES`, `RATE_LIMIT_AI_CAPACITY`, `RATE_LIMIT_AI_REFILL_MINUTES`
- `SEED_DEMO_USERS` (leave unset in `prod` so demo `EXPERT`/`FARMER` accounts and dev sample records are not created)
- `EXPERT_PASSWORD`, `FARMER_PASSWORD` (ignored in `prod` unless `SEED_DEMO_USERS=true`)
- `LLM_API_KEY`, `LLM_API_URL`, `LLM_MODEL` (leave `LLM_API_KEY` unset for built-in deterministic RAG fallback)
- `WEATHER_API_URL`, `WEATHER_GEOCODING_URL`

> [!WARNING]
> Do not enable any legacy backend service pointing at an old repository until it is updated to `Sumitrayka08/AgriNexus-AI` (`main`) and configured with strong credentials.

---

## 2. Python AI Microservice (Render — Python 3)

- **Repository**: `Sumitrayka08/AgriNexus-AI` (branch `main`)
- **Root Directory**: `ai-services`
- **Build Command**: `pip install --no-cache-dir torch torchvision --index-url https://download.pytorch.org/whl/cpu && pip install --no-cache-dir -r requirements.txt`
- **Start Command**: `uvicorn app:app --host 0.0.0.0 --port $PORT`
- **Health Check Path**: `/health`
- **Model Weights**: Confirm `ai-services/model/mobilenetv2_plant.pth` and `ai-services/model/class_names.json` are present in the deployment build.

### AI Service Environment Variable Names

- `PORT` (platform-managed by Render)
- `CONFIDENCE_THRESHOLD` (optional; defaults to `60.0`)

---

## 3. React + Vite Frontend (Vercel)

- **Repository**: `Sumitrayka08/AgriNexus-AI` (branch `main`)
- **Root Directory**: `frontend`
- **Framework Preset**: `Vite`
- **Build Command**: `npm run build`
- **Output Directory**: `dist`
- **SPA Fallback**: Configured in `frontend/vercel.json`

### Vercel Environment Variable Name

- `VITE_API_BASE_URL` (Render backend URL with `/api` suffix; never put secrets in `VITE_*` variables)
- Confirm the live Vercel origin (`https://<your-vercel-domain>`) is included in the backend's `CORS_ALLOWED_ORIGINS`.

---

## 4. Post-Deploy Verification

Run [`scripts/verify-live.ps1`](../scripts/verify-live.ps1) with your deployed URLs:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify-live.ps1 `
  -BackendUrl "https://<backend-host>" `
  -AiUrl "https://<ai-host>" `
  -FrontendUrl "https://<frontend-host>"
```
