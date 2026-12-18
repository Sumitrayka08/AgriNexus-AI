# AgriNexus AI — TEJAS Engineering Expo Submission Pack

**Title:** AgriNexus AI — Multilingual Intelligent Farm Advisory & Explainable Plant Pathology Platform  
**Live Deployment:** https://agrinexus-ai-frontend.vercel.app  
**Source Repository:** https://github.com/Sumitrayka08/AgriNexus-AI

## Two-Sentence Pitch

AgriNexus AI helps farmers diagnose leaf diseases, track soil and crops, and receive weather-aware agronomic advice in **English, Hindi, and Telugu** from any browser or installable mobile PWA. Every AI prediction combines crop-aware plant pathology (`38` classes across `14` crops), visual explainability, farmer feedback logging, and downloadable diagnostic PDFs backed by a Spring Boot 4 + MySQL API.

---

## Problem & Solution

- **Problem:** Smallholder farmers often lack rapid local crop-disease triage, struggle with English-only advisory tools, lose access in areas with patchy cellular connectivity, and receive black-box AI predictions with no confidence guidance or weather context.
- **Solution:** AgriNexus AI provides a decoupled 3-tier platform with:
  1. **Farmer-only self-registration** (`FARMER`) and strict server-side RBAC for agricultural experts (`EXPERT`) and administrators (`ADMIN`).
  2. **Multilingual UI (`en`, `hi`, `te`)** (`574` audited translation keys) with lazy Noto Devanagari/Telugu typography and Indian locale formatting.
  3. **Weather-aware agronomy** pulling live 7-day Open-Meteo forecasts into farm dashboards, crop recommendations, and irrigation guidance.
  4. **MobileNetV2 leaf disease scanning** (`38` PlantVillage classes / `14` crops) with magic-byte upload security, `POST /api/crop-image/{id}/feedback` accuracy tracking, and OpenPDF diagnostic reports in `Asia/Kolkata` (`IST`).
  5. **Field resilience** via an installable PWA (`manifest.webmanifest` + Workbox `sw.js`), IndexedDB offline scan queue, browser Web Speech tools, and an "Open on phone" QR modal.

---

## Verified Feature Status

| Capability | Status | Scope / Evidence |
| :--- | :--- | :--- |
| Public homepage, `/register`, `/farmer/dashboard` | **Verified Live** | `HTTP 200` on Vercel (`main` @ `262ed4c`) |
| PWA manifest (`/manifest.webmanifest`) & Service Worker (`/sw.js`) | **Verified Live** | `HTTP 200` on Vercel; wired to `backend-2-w4b0.onrender.com/api` |
| Backend health (`/api/health`), `X-Request-Id`, Swagger disabled in prod | **Verified Live** | `HTTP 200 {"status":"UP"}`; `/swagger-ui/index.html` & `/v3/api-docs` return `404` |
| Strict CORS & stateless JWT RBAC (`401`/`403`) | **Verified Live** | Allows Vercel origin; rejects `evil.example.com` (`403`); farmer blocked (`403`) on `/api/admin/analytics` and `/api/expert/queries` |
| Farmer-only registration hardening (`EXPERT`/`ADMIN` requests forced to `FARMER`) | **Verified Live** | Tested on `POST /api/auth/register` + `GET /api/auth/me` |
| Multi-farm management + live Open-Meteo 7-day weather & crop/soil logs | **Verified Live** | Tested with Karimnagar & Nizamabad plots (`GET /api/weather?farmId=`) |
| AI warmup (`/api/ai/warmup`), supported crop list (`/api/crop-image/crops`, `14` crops), scan persistence & `V4` feedback (`POST /api/crop-image/{id}/feedback`) | **Verified Live** | Backend returns `state: "ready"` once AI wakes; persisted scan `#4` and feedback `#1` (`V4` active on Aiven MySQL) |
| Diagnostic PDF report (`GET /api/crop-image/{id}/report`) | **Verified Live** | `%PDF-` verified; inspected stream confirms `2026-12-18 09:29 IST (Asia/Kolkata)` and `Selected Crop: Apple` |
| Crop-aware softmax filtering (`?crop=Apple`), Top-3 differential bars, `low_confidence` flag, and Grad-CAM heatmap overlay | **Local Only** *(Live AI service outdated)* | Verified locally (`5/5` AI `pytest` + `7/7` local smoke tests + `docs/screenshots/scanner-gradcam-en.png`); live `agrinexus-ai-service.onrender.com` still serves a pre-Phase-3 image (`404` on `/model-info` and `/crops`, single prediction only on `/predict`) until redeployed from `ai-services/` |
| Browser Web Speech voice input/read-aloud (`en-IN`, `hi-IN`, `te-IN`) & Admin Model Evaluation UI | **Local Only** *(Automated UI/unit suite)* | Verified in Vitest (`PhaseDVoice.test.jsx`, `AdminModelEvaluation.test.jsx`) and Playwright showcase captures |

---

## System Architecture

```mermaid
flowchart TD
    Browser["Farmer / Expert / Admin Browser (React 19 PWA + IndexedDB Offline Queue + Web Speech)"]
    Backend["Spring Boot 4.1.1 API (Java 17 · JWT/RBAC · Bucket4j · Flyway V1-V4 · OpenPDF)"]
    DB[("Aiven MySQL 8.4 (14 Tables · Flyway V1-V4)")]
    AI["FastAPI + PyTorch MobileNetV2 (38 Classes · 14 Crops · 8.9 MB)"]
    Weather["Open-Meteo Weather & Geocoding API"]

    Browser -->|HTTPS + JSON / Image| Backend
    Backend <--> DB
    Backend -->|POST /predict + /health| AI
    Backend -->|Cached 7-Day Forecast| Weather
```

---

## Tech Stack

- **Frontend:** React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios, `react-i18next` (`574` keys across `en`/`hi`/`te`), Recharts, Workbox (`vite-plugin-pwa`), `qrcode`, Vitest (`35` tests), Playwright + Axe-Core (`10` E2E specs)
- **Backend:** Java `17`, Spring Boot `4.1.1`, Spring Security, JJWT `0.12.6`, Bucket4j `8.14`, Caffeine, Flyway (`V1`–`V4`), Hibernate `ddl-auto=validate` (`prod`), OpenPDF `1.3.43`, Spring Actuator (`75` Maven unit/integration tests)
- **AI Microservice:** Python, FastAPI, Uvicorn, PyTorch, Torchvision (`MobileNetV2`, `38` PlantVillage classes, `8.9 MB` weights), Pillow, NumPy, Pytest (`5` tests)
- **Infrastructure:** Vercel (`frontend/`), Render (`backend/` Docker & `ai-services/` Python), Aiven Cloud MySQL `8.4`, GitHub Actions CI

---

## Try It in 2 Minutes

1. Open **https://agrinexus-ai-frontend.vercel.app**. *(Free-tier Render services spin down after inactivity; the first API request can take ~1 minute to wake up.)*
2. Click **Create an account** (`/register`) to register a new `FARMER` account *(note: the planned demo account `demo.farmer@agrinexus.com` is reserved for demo setup and was not pre-registered here because no demo password was supplied during automation)*.
3. Add a farm (for example, `Karimnagar, Telangana`) under **My Farms** to view the live **7-Day Farm Weather Forecast** on the dashboard.
4. Open **Disease Scanner**, pick an optional crop (`Apple`, `Tomato`, etc.), upload a leaf photo, run analysis, submit **Yes/No feedback**, and download the diagnostic PDF report.
5. Switch languages (`English` / `हिन्दी` / `తెలుగు`) from the top navigation bar or click **Open on phone** for the instant QR launcher.

---

## Live Screenshots (`docs/screenshots/`)

- Live deployment captures (`main` @ `262ed4c`):
  - [`live-login.png`](screenshots/live-login.png) & [`live-register.png`](screenshots/live-register.png) — Farmer-only public auth pages
  - [`live-dashboard-en.png`](screenshots/live-dashboard-en.png), [`live-dashboard-hi.png`](screenshots/live-dashboard-hi.png), [`live-dashboard-te.png`](screenshots/live-dashboard-te.png) — Telangana farms & live 7-day Open-Meteo weather in English, Hindi & Telugu
  - [`live-scanner.png`](screenshots/live-scanner.png) & [`live-history.png`](screenshots/live-history.png) — Live scan (`73.4%`, crop badge, feedback UI) and persisted history
- Full Phase B–F local/showcase capture with updated AI service:
  - [`scanner-gradcam-en.png`](screenshots/scanner-gradcam-en.png), [`admin-evaluation-en.png`](screenshots/admin-evaluation-en.png), [`mobile-scanner-te.png`](screenshots/mobile-scanner-te.png)

---

## Honest Limitations

- **Free-tier cold starts:** Render free instances spin down when idle; initial backend/AI wake-up can take ~1 minute (and the initial AI wake probe took over 3 minutes in one automated check).
- **Lab dataset vs. real fields:** MobileNetV2 (`mobilenetv2_plant.pth`) was trained on controlled PlantVillage lab-style leaf images; real field accuracy has **not** been measured because no field `eval_data/` dataset is present in the repository yet.
- **Translations:** Hindi and Telugu strings are AI-generated and await native agronomic/linguistic review.
- **Browser speech dependency:** Voice input and Telugu read-aloud (`te-IN`) depend on the visitor's browser and OS speech packs.
- **PDF export language:** Downloadable PDF reports use English Helvetica text (`IST / Asia/Kolkata` timestamps); full Hindi and Telugu UI views appear on-screen.
- **PWA caching:** Installed mobile PWAs may require an extra reload to activate a newly deployed service worker.

---

## Planned Next *(NOT Built — Future Roadmap Only)*

> The following items are **not** implemented in the current prototype and are planned next work:

- Voice-first icon-driven interface with optional **Bhashini** speech/translation integration
- Rain-aware spray-timing guidance layered on top of hourly precipitation windows
- Government scheme and crop-insurance matcher backed by curated, source-linked data
- Geo-tagged crop loss documentation with tamper-evident hashing
- Community farm equipment pooling pilot

---

## Team & Mentor Details

- **Institution:** Anurag University — TEJAS Engineering Expo
- **Team ID / Stall:** `[TO FILL: Expo Year / Stall Number]`
- **Team Members:** `[TO FILL: Student Names & Roll Numbers]`
- **Faculty Guide / Mentor:** `[TO FILL: Guide Name & Department]`
- **Measured Field Evaluation (`ai-services/evaluate.py`):** `[TO FILL: accuracy % on N field-collected photos, before & after crop filtering]`

---

## Remaining `[TO FILL]` Checklist

- [ ] Fill `[TO FILL: Year / Stall Number]` in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
- [ ] Fill `[TO FILL: Names & Roll Numbers]` in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
- [ ] Fill `[TO FILL: Guide Name & Department]` in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
- [ ] Fill `[TO FILL: Team ID]` badge in `docs/POSTER.md`
- [ ] *(Optional if field photos collected)* Collect `eval_data/<ClassName>/*.jpg`, run `python ai-services/evaluate.py`, and fill measured field accuracy in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
