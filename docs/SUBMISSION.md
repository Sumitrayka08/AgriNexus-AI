# AgriNexus AI — TEJAS Engineering Expo Submission Pack

**Title:** AgriNexus AI — Multilingual Intelligent Farm Advisory & Explainable Plant Pathology Platform  
**Live Frontend:** https://agrinexus-ai-frontend.vercel.app  
**Live Backend:** https://backend-2-w4b0.onrender.com  
**Live AI Service:** https://agrinexus-ai-service-rf6v.onrender.com  
**Source Repository:** https://github.com/Sumitrayka08/AgriNexus-AI

## Two-Sentence Pitch

AgriNexus AI helps farmers diagnose leaf diseases, track farms, crops, and soil, and view weather-aware insights in **English, Hindi, and Telugu** at https://agrinexus-ai-frontend.vercel.app. Backed by a Spring Boot 4 REST API, Flyway-managed MySQL, Open-Meteo 7-day forecasts, and a PyTorch MobileNetV2 microservice (`38` classes across `14` crops), every live scan returns crop-filtered **Top-3 predictions**, **low-confidence warnings**, **Grad-CAM visual heatmaps**, farmer feedback logging, and timestamped **`IST` diagnostic PDFs**.

---

## Problem & Solution

- **Problem:** Smallholder farmers often lack rapid local crop-disease triage, struggle with English-only advisory tools, lose context without local weather forecasts, and receive unexplained AI predictions with no confidence guidance.
- **Solution:** AgriNexus AI provides a decoupled 3-tier platform with:
  1. **Farmer-only self-registration** (`FARMER`) and strict server-side RBAC for agricultural experts (`EXPERT`) and administrators (`ADMIN`).
  2. **Multilingual UI (`en`, `hi`, `te`)** (`574` audited translation keys) with lazy Noto Devanagari/Telugu typography and Indian locale formatting.
  3. **Weather-aware farm management** integrating live 7-day Open-Meteo forecasts into Telangana farm dashboards (`Karimnagar`, `Nizamabad`) alongside crop and soil logs.
  4. **Explainable MobileNetV2 leaf disease scanning** (`38` PlantVillage classes / `14` crops) returning crop-filtered softmax probabilities (`crop_filter_applied`), Top-3 differential predictions, `<60%` `low_confidence` advisories, `Grad-CAM` overlays, `POST /api/crop-image/{id}/feedback`, and OpenPDF reports in `Asia/Kolkata` (`IST`).
  5. **Mobile & resilience readiness** via an installable PWA manifest & Workbox service worker, paired with offline scan queueing, QR launcher, and Web Speech tools *(supported, verified by automated tests)*.

---

## Feature Verification Status

| Capability | Status | Scope / Evidence |
| :--- | :--- | :--- |
| Public homepage, `/register`, `/farmer/dashboard` | **Verified Live** | `HTTP 200` on Vercel (`main`) |
| PWA manifest (`/manifest.webmanifest`) & Service Worker (`/sw.js`) | **Verified Live** | `HTTP 200` on Vercel; bundle targets `backend-2-w4b0.onrender.com/api` |
| Backend health (`/api/health`), `X-Request-Id`, Swagger disabled in prod | **Verified Live** | `HTTP 200 {"status":"UP"}`; `/swagger-ui/index.html` & `/v3/api-docs` return `404` |
| Strict CORS & stateless JWT RBAC (`401`/`403`) | **Verified Live** | Allows Vercel origin; rejects `evil.example.com` (`403`); farmer blocked (`403`) on `/api/admin/analytics` and `/api/expert/queries` |
| Farmer-only registration hardening (`EXPERT`/`ADMIN` forced to `FARMER`) | **Verified Live** | Tested on `POST /api/auth/register` + `GET /api/auth/me` |
| Multi-farm management + live Open-Meteo 7-day weather, crops & soil logs | **Verified Live** | Verified with `demo.farmer@agrinexus.com` (`Karimnagar` & `Nizamabad` plots) |
| Multilingual UI switching (`en`, `hi`, `te`) on live dashboard | **Verified Live** | Verified via live Playwright captures (`live-dashboard-en/hi/te.png`) |
| AI warmup (`/api/ai/warmup`), `/crops` (`14` crops), crop-aware softmax filtering (`?crop=Apple`), Top-3 predictions, `<60%` `low_confidence`, and Grad-CAM heatmap overlay | **Verified Live** | Backend + `https://agrinexus-ai-service-rf6v.onrender.com`: `Apple` scan → `Apple___Apple_scab` (`51.46%`, `lowConfidence=true`, `cropFilterApplied=true`, `3` predictions, Grad-CAM PNG); uncropped → `Tomato___healthy` (`73.36%`, `cropFilterApplied=false`, `3` predictions, Grad-CAM PNG); `5/5` direct AI stability calls passed (`1.08s–2.73s`) |
| `V4` feedback API (`POST /api/crop-image/{id}/feedback`) & Diagnostic PDF report (`GET /api/crop-image/{id}/report`) | **Verified Live** | `%PDF-` (`4072` bytes) verified with `Top-3 Differential Predictions` table, `Apple scab`, and `IST (Asia/Kolkata)` timestamp |
| Browser Web Speech voice input/read-aloud (`en-IN`, `hi-IN`, `te-IN`), IndexedDB offline scan queue, & Admin Model Evaluation UI (`/admin/evaluation`) | **Supported, verified by automated tests** | Verified in Vitest (`PhaseDVoice.test.jsx`, `PhaseEPwaQr.test.jsx`, `AdminModelEvaluation.test.jsx`) & Playwright (`mobile-scanner-te.png`, `admin-evaluation-en.png`); not exercised interactively in a physical mobile/admin browser session during automated live checks |

---

## System Architecture

```mermaid
flowchart TD
    Browser["Farmer / Expert / Admin Browser (React 19 PWA)"]
    Backend["Spring Boot 4.1.1 API (Java 17 · JWT/RBAC · Bucket4j · Flyway V1-V4 · OpenPDF)"]
    DB[("Aiven MySQL 8.4 (14 Tables · Flyway V1-V4)")]
    AI["FastAPI + PyTorch MobileNetV2 (agrinexus-ai-service-rf6v · 38 Classes · 14 Crops · Grad-CAM)"]
    Weather["Open-Meteo Weather & Geocoding API"]

    Browser -->|HTTPS + JSON / Image| Backend
    Backend <--> DB
    Backend -->|POST /predict?crop=&gradcam=| AI
    Backend -->|Cached 7-Day Forecast| Weather
```

---

## Tech Stack

- **Frontend:** React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios, `react-i18next` (`574` keys across `en`/`hi`/`te`), Recharts, Workbox (`vite-plugin-pwa`), `qrcode`, Vitest (`36` tests), Playwright + Axe-Core (`10` E2E specs)
- **Backend:** Java `17`, Spring Boot `4.1.1`, Spring Security, JJWT `0.12.6`, Bucket4j `8.14`, Caffeine, Flyway (`V1`–`V4`), Hibernate `ddl-auto=validate` (`prod`), OpenPDF `1.3.43`, Spring Actuator (`77` Maven unit/integration tests)
- **AI Microservice:** Python, FastAPI, Uvicorn, PyTorch, Torchvision (`MobileNetV2`, `38` PlantVillage classes, `8.9 MB` weights, memory-bounded `no_grad` + `autograd.grad` Grad-CAM), Pillow, NumPy, Pytest (`6` tests)
- **Infrastructure:** Vercel (`frontend/`), Render (`backend/` Docker & `ai-services/` Python at `https://agrinexus-ai-service-rf6v.onrender.com`), Aiven Cloud MySQL `8.4`, GitHub Actions CI

---

## Try It in 2 Minutes

1. Open **https://agrinexus-ai-frontend.vercel.app**. *(Free-tier Render services spin down after inactivity; the first API request can take ~1 minute to wake up.)*
2. Sign in with the pre-seeded live demo account **`demo.farmer@agrinexus.com`** *(password stored privately outside Git in `C:\Users\rayka\Desktop\AgriNexus-Backups\demo-account.txt`)* **or** click **Create an account** (`/register`) to register a fresh `FARMER` account.
3. Open **Dashboard** to inspect the pre-configured **Karimnagar** and **Nizamabad** Telangana plots and live **7-Day Farm Weather Forecast**.
4. Open **Disease Scanner**, choose an optional crop (`Apple`, `Tomato`, etc.), upload a leaf photo, click **Run Neural Analysis**, and inspect the **Grad-CAM Attention Heatmap**, **Top-3 Differential Predictions**, and **Yes/No feedback** buttons.
5. Open **Scan History** to view charts and download the timestamped (`IST / Asia/Kolkata`) PDF report, or switch **English / हिन्दी / తెలుగు** in the top bar.

---

## Live Screenshots (`docs/screenshots/`)

- Live deployment captures (logged into `demo.farmer@agrinexus.com` against `backend-2-w4b0` + `agrinexus-ai-service-rf6v`):
  - [`live-login.png`](screenshots/live-login.png) & [`live-register.png`](screenshots/live-register.png) — Farmer-only public auth pages
  - [`live-dashboard-en.png`](screenshots/live-dashboard-en.png), [`live-dashboard-hi.png`](screenshots/live-dashboard-hi.png), [`live-dashboard-te.png`](screenshots/live-dashboard-te.png) — Karimnagar & Nizamabad plots + live 7-day Open-Meteo weather in English, Hindi & Telugu
  - [`live-scanner.png`](screenshots/live-scanner.png) — Live crop-filtered `Apple` scan showing `Apple___Apple_scab` (`51.5%`), `<60%` advisory, `Crop filter active`, Top-3 bars, and Grad-CAM Attention Heatmap
  - [`live-history.png`](screenshots/live-history.png) — Live scan history charts, Grad-CAM preview, Top-3 summary, and `PDF Report` export
- Local/automated showcase captures:
  - [`admin-evaluation-en.png`](screenshots/admin-evaluation-en.png), [`mobile-scanner-te.png`](screenshots/mobile-scanner-te.png)

---

## Honest Limitations

- **Free-tier cold starts:** Render free instances spin down when idle; initial wake-up can take ~1 minute before services respond normally.
- **Lab dataset vs. real fields:** MobileNetV2 (`mobilenetv2_plant.pth`) was trained on controlled PlantVillage lab-style leaf images; real field accuracy has **not** been measured because no field `eval_data/` dataset is present in the repository yet.
- **Translations:** Hindi and Telugu strings are AI-generated and await native agronomic/linguistic review.
- **Browser speech dependency:** Web Speech voice input and Telugu read-aloud (`te-IN`) are supported, verified by automated tests, and depend on visitor browser/OS speech packs.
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

- **Institution:** Anurag University — TEJAS Engineering Expo (`[TO FILL: Department & Year]`, `[TO FILL: Stall Number]`)
- **Team Name:** `[TO FILL: Team Name]`
- **Team Members:** `[TO FILL: Student Names & Roll Numbers]`
- **Faculty Guide / Mentor:** `[TO FILL: Guide Name & Department]`
- **Measured Field Evaluation (`ai-services/evaluate.py`):** Real-world field accuracy is unverified / not measured (no `eval_data/` field image set exists in the repository; model trained on `38` PlantVillage lab classes).

---

## Remaining `[TO FILL]` Checklist

- [ ] Fill `[TO FILL: Team Name]` in `docs/SUBMISSION.md` and `docs/POSTER.md`
- [ ] Fill `[TO FILL: Department & Year]` and `[TO FILL: Stall Number]` in `docs/SUBMISSION.md` and `docs/TEJAS-ABSTRACT.md`
- [ ] Fill `[TO FILL: Names & Roll Numbers]` in `docs/SUBMISSION.md` and `docs/TEJAS-ABSTRACT.md`
- [ ] Fill `[TO FILL: Guide Name & Department]` in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
- [ ] *(Optional if field photos collected)* Collect `eval_data/<ClassName>/*.jpg`, run `python ai-services/evaluate.py`, and fill measured field accuracy in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`
