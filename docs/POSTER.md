# AgriNexus AI — TEJAS Expo Poster Layout (`A1 / A0`)

> Use this blueprint directly in Canva, Figma, or PowerPoint when designing the printed stall poster. Every metric below comes from verified repository artifacts; replace `[TO FILL]` placeholders after final team sign-off.

---

## Top Header Banner
- **Title**: **AgriNexus AI** — Multilingual Farm Advisory & Explainable Leaf Disease Scanner
- **Subtitle**: English • हिन्दी • తెలుగు | Offline-Capable PWA + Spring Boot + PyTorch MobileNetV2
- **Live URLs**: `https://agrinexus-ai-frontend.vercel.app` · Backend `https://backend-2-w4b0.onrender.com` · AI `https://agrinexus-ai-service-rf6v.onrender.com`
- **Badges**: `Anurag University — TEJAS Expo` | `[TO FILL: Team Name / Dept & Year / Stall / Guide]`
- **Corner Box (Right)**: Print the live frontend QR code here (`Open on phone` inside the Navbar generates a crisp high-DPI QR) labeled **"Scan to try on your phone in 30 seconds"**.

---

## Column 1 — Problem & Farmer-First Features
1. **Why Farmers Struggle with Generic AI Apps**
   - Unexplained labels, English-only interfaces, no field connectivity, and lab-trained AI blind spots.
2. **Real-World Solutions Built**
   - **Multilingual UI (`574` audited keys)**: Full **English, Hindi & Telugu** switching with dynamic Noto Indic typography (verified live), plus browser **Web Speech (`en-IN`/`hi-IN`/`te-IN`)** *(supported, verified by automated tests)*.
   - **Telangana Farm Context**: Multi-farm management, NPK soil logs, Open-Meteo **7-day forecast**, weather-adjusted crop recommendations & daily irrigation guidance.
   - **Offline-Resilient PWA**: Live Workbox manifest & service worker + **IndexedDB offline leaf scan queue** *(supported, verified by automated tests)*.

---

## Column 2 — System Architecture & Explainable AI

```mermaid
flowchart TB
    Farmer["Farmer Mobile / Desktop Browser (React 19 PWA + Offline IndexedDB Queue + Web Speech)"]
    API["Spring Boot 4.1 API (Java 17 • JWT/RBAC • Bucket4j • Flyway V1-V4)"]
    DB[("MySQL 8.4 (Farms, Soil, Crops, Scans, Feedback, RAG Chunks)")]
    AI["FastAPI + PyTorch MobileNetV2 (38 Classes • 14 Crops • Top-3 • Grad-CAM)"]
    Weather["Open-Meteo Weather API (Geocoding + 7-Day Forecast)"]

    Farmer <-->|HTTPS + JSON / Image| API
    API <--> DB
    API -->|POST /predict?crop=&gradcam=true| AI
    API -->|Cached Forecast| Weather
```

- **Crop-Aware Filtering**: Optional **crop selector** restricts MobileNetV2 softmax across `14` canonical crops before renormalization (`38` PlantVillage classes total, `8.9 MB` weights).
- **Grad-CAM Heatmaps**: Highlights exact lesion regions on the leaf so farmers can trust why the model predicted a disease.

---

## Column 3 — Screenshots & Honest Evaluation

### Suggested Visual Panels (from `docs/screenshots/`)
1. `docs/screenshots/live-dashboard-te.png` — Live Telangana Farms, 7-Day Weather & Telugu Typography
2. `docs/screenshots/live-scanner.png` — Live Crop-Filtered Apple Scan, Top-3 Bars & Grad-CAM Heatmap
3. `docs/screenshots/live-history.png` — Live Scan History Analytics, Grad-CAM & `IST` PDF Report Export
4. `docs/screenshots/admin-evaluation-en.png` — Feedback Agreement & Offline Evaluation Panel (verified in automated UI suite)

### Measured Engineering Metrics (Verified in CI)
- **Disease Classes / Crops**: `38` PlantVillage disease classes / `14` crops (`ai-services/model/class_names.json`)
- **Automated Verification**: `77` Spring Boot tests (including `FlywaySchemaValidationTests` on `V1`–`V4`, mocked legacy/modern AI response checks, and OpenPDF `IST` report tests), `36` Vitest frontend tests (`12` suites), `10` Playwright + Axe-Core WCAG AA cross-viewport (`360`/`768`/`1280` × `en`/`hi`/`te`) E2E tests, `6` FastAPI/PyTorch pytest checks (`1.08s–2.73s` live Render stability verified across 5 consecutive calls), `574` strict i18n keys
- **Real Field Accuracy (`evaluate.py`)**: Unverified on real field photos (no `eval_data/` dataset exists in the repository)
