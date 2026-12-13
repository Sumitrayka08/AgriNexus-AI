# AgriNexus AI - Development & Setup Guide

## 1. Prerequisites
Ensure the following are installed when running outside Docker:
- **Java Development Kit (JDK)**: Java 17
- **Maven**: 3.8+ (or use `./backend/mvnw` / `backend\mvnw.cmd`)
- **Node.js**: v20.x+ (with npm)
- **Python**: v3.10+ (3.11 recommended)
- **Database**: MySQL Server 8.0+

Or use **Docker & Docker Compose** directly from the repository root.

---

## 2. Quick Start with Docker Compose

1. Create a root `.env` from the template:
   ```bash
   cp .env.example .env
   ```
   Fill in `MYSQL_ROOT_PASSWORD`, `DB_PASSWORD`, and a `JWT_SECRET` of at least 32 characters.
2. Validate and start all four services (`mysql`, `ai-services`, `backend`, `frontend`):
   ```bash
   docker compose config
   docker compose up --build
   ```
3. URLs:
   - Frontend: `http://localhost:5173`
   - Backend API / Health / Swagger UI: `http://localhost:8080/api`, `http://localhost:8080/api/health`, `http://localhost:8080/swagger-ui/index.html`
   - AI Service Health: `http://localhost:8000/health`

---

## 3. One-Command Local Launch (Recommended, No Docker)
1. Copy the local env templates:
   ```powershell
   Copy-Item backend\.env.local.example backend\.env.local
   Copy-Item frontend\.env.local.example frontend\.env.local
   ```
   Set a 32+ character `JWT_SECRET` in `backend\.env.local`. If local MySQL is not running or inaccessible, the `dev` profile automatically falls back to H2 (`DEV_H2_FALLBACK_ENABLED=true`) and `DevSampleDataSeeder` populates sample farms, crops, soil, irrigation, and analyses for the seeded farmer account.
2. Run:
   - Windows: `.\scripts\run-local.ps1`
   - Linux/macOS: `./scripts/run-local.sh`

## 4. Manual Local Setup (Without Docker)

### A. Database Setup (Optional MySQL or Automatic H2 Dev Fallback)
1. If using local MySQL, create `agrinexus_db` and optionally load [`database/seed-dev.sql`](../database/seed-dev.sql):
   ```sql
   CREATE DATABASE agrinexus_db;
   ```
2. Configure environment variables (see [`backend/.env.local.example`](../backend/.env.local.example)):
   - `DB_URL=jdbc:mysql://localhost:3306/agrinexus_db?sslMode=PREFERRED&allowPublicKeyRetrieval=true&serverTimezone=UTC`
   - `DB_USERNAME=<your-mysql-user>`
   - `DB_PASSWORD=<your-mysql-password>`
   - `JWT_SECRET=<at-least-32-character-secret>`

### B. AI Service (`ai-services/`)
```bash
cd ai-services
python -m venv venv
# Windows: .\venv\Scripts\activate | Linux/macOS: source venv/bin/activate
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8000 --reload
```

### C. Spring Boot Backend (`backend/`)
```bash
cd backend
./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
```
Backend listens on `http://localhost:8080` (`GET /api/health`, Swagger UI at `/swagger-ui/index.html`).

### D. React Frontend (`frontend/`)
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev
```
Frontend listens on `http://localhost:5173`.

---

## 5. Seeded User Accounts (Environment-Driven)
`DataInitializer` creates initial accounts only if they do not already exist and the corresponding environment variable is set (never resetting passwords on startup). In the `prod` profile, only `admin@agrinexus.com` is created; `EXPERT_PASSWORD` and `FARMER_PASSWORD` apply only in `dev` or when `SEED_DEMO_USERS=true`. When the `dev` profile starts with an empty domain schema, `DevSampleDataSeeder` also seeds demo farms, crops, soil/irrigation records, disease analyses, and an expert query for the seeded farmer account.

| Role | Email | Required Environment Variable |
| :--- | :--- | :--- |
| **Administrator** | `admin@agrinexus.com` | `ADMIN_PASSWORD` |
| **Agriculture Expert** | `expert@agrinexus.com` | `EXPERT_PASSWORD` |
| **Farmer** | `farmer@agrinexus.com` | `FARMER_PASSWORD` |

---

## 6. Verification & Testing

- **Backend tests (H2 + MockMvc + Flyway)**:
  ```bash
  cd backend
  ./mvnw test
  ```
- **Frontend unit/component tests, E2E, lint & build** (set `E2E_FARMER_PASSWORD` before running Playwright E2E):
  ```bash
  cd frontend
  npm run lint
  npm test
  npm run build
  E2E_FARMER_PASSWORD=<any-test-value> npm run test:e2e
  ```
- **AI model smoke & unit tests**:
  ```bash
  cd ai-services
  python test_model.py
  pytest -v
  ```
- **Live end-to-end API scripts** (require running backend + env vars `FARMER_PASSWORD`, `EXPERT_PASSWORD`, `ADMIN_PASSWORD`, `TEST_USER_PASSWORD`):
  ```bash
  python scripts/test_security.py
  python scripts/test_user_flow.py
  ```
