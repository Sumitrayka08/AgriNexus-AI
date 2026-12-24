# AgriNexus AI — Verified Links Sheet

**Last Measured (IST):** `2026-12-24 13:55 IST`

> **Production Database Status Note:** Aiven Cloud MySQL host `mysql-3c5609a5-sanju-cbc6.a.aivencloud.com` currently resolves as `NXDOMAIN` (`nslookup ... 8.8.8.8`), causing Render `backend-2-w4b0.onrender.com` to time out waiting for its MySQL connection pool. Live Vercel frontend and live Render AI microservice are **UP** (`HTTP 200`). Full K–N release candidate features run locally via `scripts\run-local.ps1` (`http://localhost:5173`).

| Resource | URL / Path | HTTP Status Measured | Checked At (IST) | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Live Web App (Vercel)** | https://agrinexus-ai-frontend.vercel.app/ | `200` | `2026-12-24 13:55 IST` | SPA deployed (`index-CfCS2qfQ.js`); `0` page errors, `0` failed frontend asset loads |
| **Live Login Route** | https://agrinexus-ai-frontend.vercel.app/login | `200` | `2026-12-24 13:55 IST` | Verified in Chromium Playwright |
| **Live Register Route** | https://agrinexus-ai-frontend.vercel.app/register | `200` | `2026-12-24 13:55 IST` | Verified in Chromium Playwright |
| **Live Verify Route** | https://agrinexus-ai-frontend.vercel.app/verify/SAMPLE-CHECK | `200` | `2026-12-24 13:55 IST` | Public SPA route reachable |
| **Live PWA Manifest & SW** | https://agrinexus-ai-frontend.vercel.app/manifest.webmanifest · `/sw.js` | `200` | `2026-12-24 13:55 IST` | Workbox PWA precache active |
| **Live AI Health (Render)** | https://agrinexus-ai-service-rf6v.onrender.com/health | `200` | `2026-12-24 13:53 IST` | `healthy`, `MobileNetV2`, `38` classes, `14` crops, `5/5` consecutive `/predict` (`3` with `gradcam=true`) `200 OK` (`584ms–2220ms`) |
| **Live AI Crops & Model Info** | https://agrinexus-ai-service-rf6v.onrender.com/crops · `/model-info` | `200` | `2026-12-24 13:53 IST` | `14` crops, `[224, 224]` input |
| **Live Backend Health (Render)** | https://backend-2-w4b0.onrender.com/api/health | `TIMEOUT (0)` | `2026-12-24 13:52 IST` | Blocked externally because Aiven MySQL `mysql-3c5609a5-sanju-cbc6.a.aivencloud.com:16619` returned `NXDOMAIN`; resume Aiven service in Aiven Console to restore |
| **Sample Public Verification ID (Historical Live Run)** | https://agrinexus-ai-frontend.vercel.app/verify/LOSS-25216583-DF7 | `200` (SPA shell); API `TIMEOUT (0)` | `2026-12-24 13:55 IST` | Created & verified during Phase H release (`2026-12-20`); awaits Aiven DB resume for live API query |
| **Demo Farmer Account (Email Only)** | `demo.farmer@agrinexus.com` | — | `2026-12-24 13:55 IST` | Password kept privately outside Git (`C:\Users\rayka\Desktop\AgriNexus-Backups\demo-account.txt`) |
| **GitHub Repository (`main` & Release Candidate `feature/tejas-n-docs`)** | https://github.com/Sumitrayka08/AgriNexus-AI | `200` | `2026-12-24 13:32 IST` | `main` (`75e9497`, CI `success`); full K–N stack on `origin/feature/tejas-n-docs` |
| **Key Docs on GitHub** | [README.md](https://github.com/Sumitrayka08/AgriNexus-AI/blob/main/README.md) · [SUBMISSION.md](https://github.com/Sumitrayka08/AgriNexus-AI/blob/main/docs/SUBMISSION.md) · [DEMO.md](https://github.com/Sumitrayka08/AgriNexus-AI/blob/main/docs/DEMO.md) · [FINAL-REPORT.md](https://github.com/Sumitrayka08/AgriNexus-AI/blob/main/docs/FINAL-REPORT.md) | — | — | Also mirrored on branch `feature/tejas-n-docs` including [TEST-REPORT.md](docs/TEST-REPORT.md) & [RESUME-BULLETS.md](docs/RESUME-BULLETS.md) |
| **Screenshots Folder** | [`docs/screenshots/`](screenshots/) | `20 PNGs` | `2026-12-24 13:55 IST` | `live-today-en.png`, `live-today-te.png`, `live-spray-window.png`, `live-voice.png`, `live-schemes.png`, `live-loss-report.png`, `live-equipment.png`, `live-scanner.png`, `live-history.png`, `live-dashboard-*.png`, etc. |
