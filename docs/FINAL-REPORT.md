# AgriNexus AI — Final Deployment & Live Verification Report

**Timestamp (IST):** 2026-12-18 14:52 IST  
**Live Frontend:** https://agrinexus-ai-frontend.vercel.app  
**Live Backend:** https://backend-2-w4b0.onrender.com  
**Live AI Service:** https://agrinexus-ai-service-rf6v.onrender.com  
**GitHub Repository:** https://github.com/Sumitrayka08/AgriNexus-AI

---

## 1. Step Status & Evidence

| Step | Status | Evidence |
| :--- | :--- | :--- |
| **Step 0: Pre-flight** | **PASS** | Clean tree on `main` (`945795c`); `git fetch --all` & `git pull --ff-only` synced cleanly |
| **Step 1: Verify New AI Service & Stability** | **FIXED & PASS** | Direct probe to `https://agrinexus-ai-service-rf6v.onrender.com`: `/health` (`HTTP 200`, `38` classes, `14` crops), `/model-info` (`200`, v1.2.0), `/crops` (`200`, `14` crops). Initial 5-call stress test hit `502` on call 3 due to full MobileNetV2 backward graph RSS growth on 512 MB Render; fixed via `torch.no_grad()` backbone + `autograd.grad` on `features[-1]` (`b70e6c9`, `6/6` pytest passed) |
| **Step 2: Code Fixes & Full Checks** | **PASS** | `244eeb2` updated default AI URL to `https://agrinexus-ai-service-rf6v.onrender.com`; `a4bf7c2` propagated `crop_filter_applied` from AI response & added legacy fallback guards. Verified locally: `mvnw.cmd test` **77/77**, `oxlint` **0 errors**, `i18n-audit --strict-jsx` **574 keys / 0 errors**, Vitest **36/36** (`12` files), `vite build` **OK**, Playwright + Axe **10/10**, AI `test_model.py` + `pytest` **6/6** |
| **Step 3: CI, Deploy & Live E2E Scan** | **PASS** | GitHub Actions Run `50264276930` on `a4bf7c2`: **completed / success**. Post-fix live 5-call AI stability test passed **5/5 HTTP 200** (`1.08s–2.73s`) + final `/health` `200`. Live backend scan passed both `crop=Apple` & uncropped requests (`topPredictions=3`, Grad-CAM PNG present, `cropFilterApplied` accurate) and PDF report (`4072` bytes, `%PDF-`, `Top-3 Differential Predictions`, `IST (Asia/Kolkata)`) |
| **Step 4: Demo Account & Live Screenshots** | **PASS** | Registered `demo.farmer@agrinexus.com` (`id=12`, role=`FARMER`), seeded `Manair Delta Paddy Plot` (Karimnagar) & `Nizamabad Turmeric Field` (Nizamabad) with coordinates, 2 crops, soil test, and live Apple scan (`51.5%`). Captured updated `live-scanner.png`, `live-history.png`, `live-dashboard-en.png`, `live-dashboard-hi.png`, `live-dashboard-te.png` into `docs/screenshots/` |
| **Step 5: Documentation Sync** | **PASS** | Updated `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, `docs/POSTER.md`, `README.md`, and `docs/FINAL-REPORT.md` matching live vs local-only verified status |

---

## 2. Live Scan & Stability Result Table

### Live Backend Scan (`/api/crop-image/analyze?gradcam=true`)

| Request Mode | HTTP & Latency | Disease & Confidence | Key Response Fields Present |
| :--- | :--- | :--- | :--- |
| **`crop=Apple`** (`id=8`) | `200 OK` (`7.48s`) | `Apple___Apple_scab` (`51.46%`) | `cropFilterApplied=true`, `selectedCrop="Apple"`, `lowConfidence=true`, `topPredictions` (`3` classes: `Apple___Apple_scab` `51.46%`, `Apple___healthy` `48.41%`, `Apple___Black_rot` `0.1%`), `heatmapBase64` present (`2660` chars) |
| **No crop** (`id=9`) | `200 OK` (`4.30s`) | `Tomato___healthy` (`73.36%`) | `cropFilterApplied=false`, `selectedCrop=null`, `lowConfidence=false`, `topPredictions` (`3` classes: `Tomato___healthy` `73.36%`, `Cherry_(including_sour)___Powdery_mildew` `6.76%`, `Tomato___Target_Spot` `6.75%`), `heatmapBase64` present (`5368` chars) |
| **PDF Report (`id=8`)** | `200 OK` | `Apple___Apple_scab` (`51.46%`) | `4072` bytes, `%PDF-` header, `IST (Asia/Kolkata)` timestamp, `Top-3 Differential Predictions` table, `Apple scab` label |

### Direct AI Stability Test (`https://agrinexus-ai-service-rf6v.onrender.com`)

| Run | Call #1 (`gradcam=true&crop=Apple`) | Call #2 (`gradcam=true`) | Call #3 (plain) | Call #4 (`gradcam=true&crop=Tomato`) | Call #5 (`crop=Apple`) | Final `/health` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Before `b70e6c9`** | `200` (`14.04s`) | `200` (`15.99s`) | **`502`** (`2.92s`) | **`502`** (`10.45s`) | **`502`** (`11.96s`) | **`502`** |
| **After `b70e6c9`** | **`200`** (`1.90s`) | **`200`** (`1.89s`) | **`200`** (`1.68s`) | **`200`** (`2.73s`) | **`200`** (`1.08s`) | **`200`** (`healthy`) |

---

## 3. Demo Account Details

- **Demo Farmer Email:** `demo.farmer@agrinexus.com` (`id=12`, role `FARMER`)
- **Password File Location (Outside Repo):** `C:\Users\rayka\Desktop\AgriNexus-Backups\demo-account.txt` *(never committed, never printed in logs or docs)*

---

## 4. Portal-Ready Submission Text (183 words)

> AgriNexus AI is a multilingual, full-stack agricultural advisory and explainable plant pathology platform built for smallholder farmers in English, Hindi, and Telugu (https://agrinexus-ai-frontend.vercel.app; source at https://github.com/Sumitrayka08/AgriNexus-AI). Combining a React 19 Progressive Web App on Vercel, a Spring Boot 4 / Java 17 REST API on Render, Flyway-managed Aiven MySQL persistence, and a FastAPI + PyTorch MobileNetV2 microservice covering 38 leaf disease classes across 14 crops, the platform turns browser access into transparent field decision support.
>
> Public sign-up is hardened to farmer accounts alongside strict role-based access control, CORS isolation, and farmer-only ticket scoping. Farmers manage farms with GPS coordinates, track crops and NPK soil tests, view live 7-day Open-Meteo weather forecasts on the dashboard, scan leaf photos with optional crop-aware softmax filtering, examine Top-3 differential probabilities alongside Grad-CAM attention heatmaps and low-confidence warnings (<60%), record Yes/No diagnosis feedback, and export diagnostic PDFs stamped in IST (Asia/Kolkata). Bilingual Hindi and Telugu interfaces complement English UI views cleanly, while transparent evaluation hooks and documented dataset limits keep clinical and agronomic claims grounded.

---

## 5. Manual Tasks for You After Class

1. **Delete temporary verification accounts:** Log in as `ADMIN` on `/admin/users` and delete the `livecheck+*@example.com` accounts created during automated live probes *(cannot be done here because we do not have your admin credentials)*.
2. **Suspend the OLD AI service in Render:** In your Render dashboard ("My project"), suspend the legacy `agrinexus-ai-service` (`https://agrinexus-ai-service.onrender.com`) now that `https://agrinexus-ai-service-rf6v.onrender.com` is live and wired as default.
3. **Fill `[TO FILL]` placeholders:** Complete team names, roll numbers, stall/year, and faculty guide details listed at the bottom of `docs/SUBMISSION.md`, plus `docs/TEJAS-ABSTRACT.md` and `docs/POSTER.md`.
4. **Record a 60–90s screen demo video** using `demo.farmer@agrinexus.com` (password in `C:\Users\rayka\Desktop\AgriNexus-Backups\demo-account.txt`).
5. **Reset the Aiven DB password** if it was ever pasted or shared earlier, and update `DB_PASSWORD` in Render `Backend-2`.

---

## 6. Unverified Items & Exact State of Production

- **Production deployments live now:**
  - **Frontend (`https://agrinexus-ai-frontend.vercel.app`):** Serving `main` with PWA manifest/SW and live weather + Grad-CAM + Top-3 scanner UI (`HTTP 200`).
  - **Backend (`https://backend-2-w4b0.onrender.com`):** Serving `a4bf7c2` (`prod` profile, `ddl-auto=validate`, Flyway `V1`–`V4` active on Aiven MySQL 8.4, defaulting AI calls to `agrinexus-ai-service-rf6v.onrender.com`).
  - **AI Service (`https://agrinexus-ai-service-rf6v.onrender.com`):** Serving `b70e6c9` (`version 1.2.0`, `38` classes, `14` crops, low-memory Grad-CAM fix verified stable across 5 consecutive calls).
- **What could not be verified live here:**
  - Direct SQL queries against Aiven MySQL (`flyway_schema_history`, `SHOW TABLES`) — intentionally skipped (`no AIVEN_PASSWORD` / do not connect to Aiven DB rule); `V4` functionality was verified through live `/api/crop-image/analyze` + `/feedback` + `/report`.
  - Admin endpoints/UI (`/admin/evaluation`, `/admin/users` role promotion) live click-through (verified locally in `77` backend tests & Vitest/Playwright, requires admin login).
  - Browser Web Speech microphone/read-aloud (`en-IN`/`hi-IN`/`te-IN`) & airplane-mode IndexedDB offline scan sync on physical hardware (supported, verified by automated Vitest/Playwright suites, not manually tested live).
  - Field accuracy on real farm photos via `ai-services/evaluate.py` (no `eval_data/` field dataset exists in the repository).
