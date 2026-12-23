# AgriNexus AI — TEJAS Engineering Expo Submission Pack

**Title:** AgriNexus AI — Multilingual Intelligent Farm Advisory, Explainable Plant Pathology & Community Resilience Platform  
**Live Frontend:** https://agrinexus-ai-frontend.vercel.app  
**Live Backend:** https://backend-2-w4b0.onrender.com  
**Live AI Service:** https://agrinexus-ai-service-rf6v.onrender.com  
**Source Repository:** https://github.com/Sumitrayka08/AgriNexus-AI

## Two-Sentence Pitch

AgriNexus AI helps smallholder farmers diagnose leaf diseases, check 72-hour weather-aware spray windows, find government schemes, seal geo-tagged crop loss reports with QR verification, and pool equipment/harvest transport in **English, Hindi, and Telugu** at https://agrinexus-ai-frontend.vercel.app. Backed by a Spring Boot 4 REST API, Flyway `V1`–`V7`-managed MySQL, Open-Meteo 7-day/72-hour forecasts, and a PyTorch MobileNetV2 microservice (`38` classes across `14` crops), every leaf scan returns crop-filtered **Top-3 predictions**, **low-confidence warnings**, **Grad-CAM visual heatmaps**, farmer feedback logging, and **`IST` diagnostic PDFs**.

---

## Problem & Solution

- **Problem:** Smallholder farmers often lack rapid local crop-disease triage, struggle with English-only advisory tools, risk wasting agrochemicals in rain/wind, miss scheme deadlines or lack tamper-evident loss evidence, and face high per-trip transport or machinery costs.
- **Solution:** AgriNexus AI provides a decoupled 3-tier platform with:
  1. **Farmer-only self-registration** (`FARMER`) and strict server-side RBAC for agricultural experts (`EXPERT`) and administrators (`ADMIN`).
  2. **Multilingual & Low-Literacy UI (`en`, `hi`, `te`)** (`951` audited translation keys) with Light/Dark WCAG AA contrast themes, lazy Noto Devanagari/Telugu typography, 4-step Setup Wizard, Simple Mode big-card Today Hub (`/farmer/today`), and `"Play today's brief"`.
  3. **Weather & Spray Advisory:** Live 7-day & 72-hour Open-Meteo forecasts powering Telangana farm dashboards (`Karimnagar`, `Nizamabad`), rain/wind-aware `GREEN`/`YELLOW`/`RED` spray windows (`/farmer/spray-window`), crop recommendations, and unified alerts (`/farmer/alerts`).
  4. **Explainable MobileNetV2 Leaf Disease Scanning:** `38` PlantVillage classes / `14` crops returning crop-filtered softmax probabilities (`crop_filter_applied`), Top-3 differential predictions, `<60%` `low_confidence` advisories, `Grad-CAM` overlays, `POST /api/crop-image/{id}/feedback`, and OpenPDF reports in `Asia/Kolkata` (`IST`).
  5. **Schemes, Loss Evidence & Community Pooling:** Deterministic scheme eligibility matcher (`/farmer/schemes`), EXIF-stripped SHA-256 loss reports (`/farmer/loss-report`) with OpenPDF+QR dossiers and public `/verify/<reportId>` verification, plus a pessimistic-locked equipment marketplace & `±3`-day proportional harvest truck pooling (`/farmer/equipment`).
  6. **Voice, Crop Calendar & Mobile PWA Resilience:** Installable PWA + Workbox service worker, offline scan & loss queues, Crop Growth Calendar, QR phone launcher, Web Share links, and En/Hi/Te keyword voice router (`/farmer/voice`, Web Speech API default with optional disabled Bhashini adapter).

---

## Feature Verification Status

| Capability | Status | Scope / Evidence |
| :--- | :--- | :--- |
| Public homepage, `/register`, `/login`, `/farmer/*` routes & PWA assets | **Verified Live** | `HTTP 200` on Vercel (`main`); bundle targets `backend-2-w4b0.onrender.com/api` |
| Backend health (`/api/health`), `X-Request-Id`, Swagger disabled in prod | **Verified Live** | `HTTP 200 {"status":"UP"}`; `/swagger-ui/index.html` returns `404` |
| Strict CORS, Farmer-only registration & stateless JWT RBAC (`401`/`403`) | **Verified Live** | Allows Vercel origin; rejects `evil.example.com` (`403`); farmer blocked (`403`) on `/api/admin/**` |
| Flyway `V1`–`V7` migrations + Hibernate `ddl-auto=validate` | **Verified Live (V5–V7) & MySQL 8.0.44** | Fresh `V1`–`V7` + `V1–V4`→`V5–V7` upgrade passed on real MySQL `8.0.44` (`8.4` local binary unavailable from `dev.mysql.com`); Aiven `8.4` live backend serving G/H/I endpoints |
| Phase G: Today Brief (`/api/brief/today`), 72h Spray Window, En/Hi/Te Voice Router & Simple Mode prefs | **Verified Live** | Tested live on Render (`/api/advice/spray-window` `YELLOW`, `/api/voice/query` `SPRAY_WINDOW`, `lowLiteracyMode=true`) + Vercel (`live-today-en.png`, `live-today-te.png`, `live-spray-window.png`, `live-voice.png`) |
| Phase H: Schemes Matcher (`3` SAMPLE templates, `0` MSP), Loss Draft → Photo → Finalize → `%PDF`+QR → Public `/api/public/verify/{id}` | **Verified Live** | Tested live on Render (`LOSS-25216583-DF7`, `FINAL`, `%PDF` `4668` bytes, `VERIFIED`; unknown ID `404`) + Vercel (`live-schemes.png`, `live-loss-report.png`) |
| Phase I: Equipment Listing, Phone Privacy Gating, Booking (`ACCEPT`→`COMPLETE`→`5★`), & Proportional Pool Split | **Verified Live** | Tested live 2-farmer flow (`phoneBefore=''`, `phoneAfterVisible=true`, `COMPLETED`, `5★`, `poolShares=1500.0/1500.0`) + Vercel (`live-equipment.png`) |
| Leaf Disease Scanner (`crop=Apple`, Top-3, `<60%` advisory, Grad-CAM, `IST` PDF) | **Verified Live** | Backend + `agrinexus-ai-service-rf6v` + `5/5` direct AI calls (`1.08s–2.73s`) |
| Real-phone Browser Web Speech mic/TTS (`en-IN`/`hi-IN`/`te-IN`), airplane-mode IndexedDB replay, Light/Dark themes, Onboarding Wizard, Crop Calendar, & Admin Verification UI | **Supported, verified by automated tests** | Verified by `175` Maven tests (`33` suites), `51` Vitest tests (`17` suites), `15` Playwright+Axe specs (including real `MySQL 8.0.44` journeys), `9/9` local smoke checks (`MySQL 8.0.44`), and `6` pytest tests; not exercised interactively on physical phones or live Bhashini API keys (`BHASHINI_ENABLED=false`) |

---

## System Architecture

```mermaid
flowchart TD
    Browser["Farmer / Expert / Admin Browser (React 19 PWA)"]
    Backend["Spring Boot 4.1.1 API (Java 17 · JWT/RBAC · Bucket4j · Flyway V1-V7 · OpenPDF + ZXing)"]
    DB[("Aiven MySQL 8.4 (25 Tables · Flyway V1-V7)")]
    AI["FastAPI + PyTorch MobileNetV2 (agrinexus-ai-service-rf6v · 38 Classes · 14 Crops · Grad-CAM)"]
    Weather["Open-Meteo Weather & Geocoding API"]

    Browser -->|HTTPS + JSON / Image| Backend
    Backend <--> DB
    Backend -->|POST /predict?crop=&gradcam=| AI
    Backend -->|Cached 7-Day & 72h Hourly Forecast| Weather
```

---

## Tech Stack

- **Frontend:** React `19.2`, Vite `8.3`, React Router `7.18`, Tailwind CSS `4.3`, Axios, `react-i18next` (`951` keys across `en`/`hi`/`te`), Recharts, Workbox (`vite-plugin-pwa`), `qrcode`, Vitest (`51` tests across `17` files), Playwright + Axe-Core (`15` E2E specs)
- **Backend:** Java `17`, Spring Boot `4.1.1`, Spring Security, JJWT `0.12.6`, Bucket4j `8.14`, Caffeine, Flyway (`V1`–`V7`), Hibernate `ddl-auto=validate` (`prod`), OpenPDF `1.3.43`, ZXing Core `3.5.3`, Spring Actuator (`175` Maven unit/integration tests across `99` documented endpoints)
- **AI Microservice:** Python, FastAPI, Uvicorn, PyTorch, Torchvision (`MobileNetV2`, `38` PlantVillage classes, `8.9 MB` weights, memory-bounded `no_grad` + `autograd.grad` Grad-CAM), Pillow, NumPy, Pytest (`6` tests)
- **Infrastructure:** Vercel (`frontend/`), Render (`backend/` Docker & `ai-services/` Python at `https://agrinexus-ai-service-rf6v.onrender.com`), Aiven Cloud MySQL `8.4`, GitHub Actions CI

---

## Try It in 2 Minutes

1. Open **https://agrinexus-ai-frontend.vercel.app**. *(Free-tier Render services spin down after inactivity; the first API request can take ~1 minute to wake up.)*
2. Sign in with **`demo.farmer@agrinexus.com`** *(password saved privately outside Git)* or register a fresh `FARMER` account at `/register`.
3. Explore **Today Home** (`/farmer/today`), click **Play today's brief**, open **Best Time to Spray** (`/farmer/spray-window`), or try **Ask by Voice** (`/farmer/voice`).
4. Try **Disease Scanner**, **Schemes & MSP** (`/farmer/schemes`), **Loss Evidence** (`/farmer/loss-report`), and **Equipment & Pool** (`/farmer/equipment`), and toggle **English / हिन्दी / తెలుగు** in the header.

---

## Live Screenshots (`docs/screenshots/`)

- Live deployment captures (`https://agrinexus-ai-frontend.vercel.app`):
  - [`live-login.png`](screenshots/live-login.png), [`live-register.png`](screenshots/live-register.png)
  - [`live-today-en.png`](screenshots/live-today-en.png), [`live-today-te.png`](screenshots/live-today-te.png) — Today Hub in English & Telugu
  - [`live-spray-window.png`](screenshots/live-spray-window.png), [`live-voice.png`](screenshots/live-voice.png) — 72h spray timeline & voice assistant
  - [`live-schemes.png`](screenshots/live-schemes.png), [`live-loss-report.png`](screenshots/live-loss-report.png), [`live-equipment.png`](screenshots/live-equipment.png)
  - [`live-dashboard-en.png`](screenshots/live-dashboard-en.png), [`live-dashboard-hi.png`](screenshots/live-dashboard-hi.png), [`live-dashboard-te.png`](screenshots/live-dashboard-te.png), [`live-scanner.png`](screenshots/live-scanner.png), [`live-history.png`](screenshots/live-history.png)

---

## Honest Limitations

- **Free-tier cold starts:** Render free instances spin down when idle; initial wake-up can take ~1 minute before services respond normally.
- **Sample Schemes & Empty MSP:** Seeded schemes carry explicit `SAMPLE - verify at the official portal` notices; `msp_prices` starts empty until curated by an Admin (`docs/DATA-DRAFTS/schemes-draft.json` holds unverified portal reference drafts only).
- **Tamper-evident vs. tamper-proof:** Loss report SHA-256 hashes + PDF QR verify records stored by AgriNexus; they do not replace statutory government/insurer field panchnamas.
- **Off-platform payments:** Equipment rental bookings and harvest pools compute transparent INR estimates and coordinate farmers without processing money in-app.
- **Lab dataset vs. real fields:** MobileNetV2 (`mobilenetv2_plant.pth`) was trained on controlled PlantVillage lab-style leaf images; real field accuracy has **not** been measured (`eval_data/` not populated).
- **Browser speech & PDFs:** Web Speech voice depends on browser/OS speech packs (`BHASHINI_ENABLED=false` by default). PDF exports remain English (`IST`) for font compatibility while full Hindi/Telugu render in the UI.

---

## Team & Mentor Details

- **Institution:** Anurag University — TEJAS Engineering Expo (`[TO FILL: Department & Year]`, `[TO FILL: Stall Number]`)
- **Team Name:** `[TO FILL: Team Name]`
- **Team Members:** `[TO FILL: Student Names & Roll Numbers]`
- **Faculty Guide / Mentor:** `[TO FILL: Guide Name & Department]`
- **Measured Field Evaluation (`ai-services/evaluate.py`):** Real-world field accuracy is unverified / not measured (no `eval_data/` field image set exists in the repository; model trained on `38` PlantVillage lab classes).

---

## Remaining `[TO FILL]` Checklist

- [ ] Fill `[TO FILL: Team Name]`, `[TO FILL: Department & Year]`, `[TO FILL: Stall Number]`, `[TO FILL: Names & Roll Numbers]`, and `[TO FILL: Guide Name & Department]` in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`.
- [ ] Log in as `ADMIN` and delete the throwaway `livecheck+*@example.com` test accounts listed in `docs/FINAL-REPORT.md`.
