# AgriNexus AI — Comprehensive Quality & Verification Report

**Database Engine Tested Locally:** MySQL `8.0.44` (`127.0.0.1:3399`, `LOCAL_DB_MODE=mysql`, `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`) & H2 `2.4` `MODE=MySQL`  
**Audit Date:** 2026-12-23 IST

---

## 1. Automated Test Suite Results

| Layer / Command | Scope | Result | Details |
| :--- | :--- | :--- | :--- |
| Backend (`.\mvnw.cmd -q test`) | `33` JUnit/MockMvc test classes | **PASS (`175/175`)** | `0` failures, `0` errors, `0` skipped. Includes `EndpointInventoryAndSecurityTests` (`99` endpoints), `AbusePrivacyAndConcurrencyTests`, `VoiceIntentServiceTests` (`49` En/Hi/Te phrases), `PhaseMWorkflowTests`, `FlywaySchemaValidationTests` (`V1`–`V7`), `ProdSafetyTests`. *(Re-running right after `@Transactional(readOnly = true)` polish in `SchemeEligibilityService` before merge.)* |
| Frontend Unit & Component (`npm test -- --run`) | `17` Vitest test suites | **PASS (`51/51`)** | Covers Auth, ProtectedRoute, Login, Farmer-only Register, Image Analysis 503 auto-retry, History/PDF, AdminUsers, AdminModelEvaluation, Phase C/D/E/G/H/I & Phase M (`FarmerOnboardingWizard`, `CropCalendar`, `scanExplain`, `AdminSchemes`, `shareOrCopy`), plus `LandingPage` & `ThemeProvider`. |
| Frontend Lint & Bundle (`npm run lint`, `npm run build`) | Oxlint + Vite `8.3.3` + Workbox PWA | **PASS (`0` errors)** | `React.lazy` route splitting + vendor chunks reduced main entry JS from `1,388.51 kB` (`374.32 kB` gzip) to `324.07 kB` (`86.81 kB` gzip). `181` precached PWA assets. |
| i18n Parity & Hardcoded JSX (`node scripts/i18n-audit.mjs --strict-jsx`) | `en.json`, `hi.json`, `te.json` + all JSX files | **PASS (`951` keys)** | `0` missing keys, `0` translation warnings, `0` hardcoded JSX text hints (`docs/i18n-review.csv`). |
| Accessibility & Responsive E2E (`npx playwright test e2e/i18n-a11y.spec.js e2e/disease-scan.spec.js`) | `360px`/`768px`/`1280px` × `en`/`hi`/`te` × Dark & Light + Scanner E2E | **PASS (`14/14`)** | `0` Axe-Core serious/critical WCAG AA violations, `0` horizontal overflow, `0` raw translation keys, `0` console/page errors across Landing `/`, Auth, Farmer, Expert, and Admin pages. |
| Real-Stack Full MySQL QA (`E2E_REAL_STACK=1 npx playwright test e2e/real-stack-qa.spec.js`) | Real Chromium against local AI (`8000`) + Spring Boot (`MySQL 8.0.44`, `ddl-auto=validate`) + Vite | **PASS (`1/1`, `1.4m`)** | Verifies `/` + theme toggle, registration policy, Onboarding Wizard skip, Farm XSS check, Crop Growth Calendar, Leaf Scan (`crop=Apple`) + Grad-CAM + Explain + Offline Scan Queue replay, History PDF, Today/Spray/Voice/Alerts/Schemes (`en`/`hi`/`te`), Loss Report + Offline Queue + Verify, 2-farmer Equipment privacy/rating + Pool, Expert response, Admin portals with `0` console/page/4xx+/failed requests. |
| Local Stack Smoke Test (`scripts/smoke-test.ps1`) | Live AI + Spring Boot (`MySQL 8.0.44`) + Vite dev server | **PASS (`9/9`)** | Covers AI `/health` (`38` classes), `/api/health`, CORS preflight, all 3 role logins, RBAC (`403`/`200`), Farm/Crop/Rec/Disease scan, Frontend bundle URL, G–I modules, and L–M (`/api/public/status`, draft import hidden from farmers, `IST` alerts). |
| AI Microservice (`pytest -q` & `python test_model.py`) | FastAPI + PyTorch MobileNetV2 (`38` classes) | **PASS (`6/6` + smoke)** | Smoke check on `sample-leaf.png`: `Tomato___healthy` (`73.36%`). Live field accuracy against external farm photos remains unverified (no `eval_data/` dataset). |

---

## 2. Performance, Privacy & Load Sanity

- **Lighthouse Mobile CLI (`npx lighthouse` against `vite preview`):**
  - `/` (Landing page): **Performance `88`**, **Accessibility `100`**, `FCP 0.8s`, `LCP 0.8s`, `TBT 470ms`, `CLS 0`. *(Only opportunity flagged <90: `unused-javascript` `~37 KiB`.)*
  - `/login`: **Performance `84`**, **Accessibility `98`**, `FCP 0.9s`, `LCP 0.9s`, `TBT 640ms`, `CLS 0.001`. *(Only opportunity flagged <90: `unused-javascript` `~57 KiB`.)*
  - Authenticated `/farmer/dashboard` & `/farmer/image-analysis`: Not measured via standalone CLI Lighthouse (SPA route guard redirects unauthenticated headless sessions to `/login`; audited via Playwright + Axe-Core with `0` serious/critical WCAG AA violations and `10.66 kB` / `19.86 kB` lazy JS chunks).
- **Local Load Sanity (`50` concurrent threads × `30s` against local `MySQL 8.0.44`, no external warmup pre-run):**
  - `1,897` total requests (`63.2` req/s), **`0` HTTP `>= 500`**, **`0` non-2xx** across `/api/health`, `/api/schemes/matched`, `/api/advice/spray-window`, `/api/equipment`.
  - Latencies: `p50 = 333.9 ms`, `p95 = 1104.4 ms`, `p99 = 11678.4 ms` (tail driven by initial uncached concurrent calls to external Open-Meteo API). In Phase K's warmed baseline, `50` concurrent × `30s` recorded `10,207` reqs (`340.2` req/s), `p50 = 93.7 ms`, `p95 = 358.5 ms`, `p99 = 737.9 ms`, `0` errors.
- **Backend Log Privacy Scan (`be-qa.log`):** `0` leaked passwords, JWT secrets, Bearer tokens, farmer phone numbers, farm coordinates, or raw voice transcripts.
