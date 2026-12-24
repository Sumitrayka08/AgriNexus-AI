# AgriNexus AI — Release Candidate K–N & Production Audit Final Report

**Timestamp (IST):** `2026-12-24 13:56 IST`  
**Local Working Repository:** `C:\Users\rayka\Desktop\AgriNexus-AI-clean`  
**Live Frontend:** https://agrinexus-ai-frontend.vercel.app  
**Live Backend:** https://backend-2-w4b0.onrender.com *(temporarily timing out because Aiven Cloud MySQL is offline/`NXDOMAIN`)*  
**Live AI Service:** https://agrinexus-ai-service-rf6v.onrender.com *(healthy, 38 classes)*  
**GitHub Repository:** https://github.com/Sumitrayka08/AgriNexus-AI  
**Baseline before release (`LAST_GOOD`):** `95d45fd15ecad5ab7f0b048b913f1901a30261de`

---

## 1. Initial State Discovered & Branch-by-Branch Execution

- **Step 0 State (`95d45fd`):** `main` was clean with green CI (`50593577003`, `success`) covering Phases 0–J (`Flyway V1–V7` deployed). All earlier branches `chore/prod-config` through `feature/tejas-pdf-polish` were ancestors of `origin/main`.
- **Database Cleanup (`Step 1`):** `NOT DONE, needs admin` (`AIVEN_PASSWORD` was empty and Aiven DNS `mysql-3c5609a5-sanju-cbc6.a.aivencloud.com` later confirmed offline/`NXDOMAIN`).

| Phase / Branch | Commit (`HEAD`) | Tests Verified | Merge / Push Status | Live Production Result |
| :--- | :--- | :--- | :--- | :--- |
| **K (`feature/tejas-k-qa-hardening`)** | `c976bad` | `124` Maven, K5 load (`340.2 rps`, `0` 5xx), K3 `0` leaks, real MySQL `8.0.44` E2E (`46.0s`) | Merged into `main` (`75e9497d`); GitHub CI `success` | **STOPPED MERGE CHAIN**: `backend-2-w4b0.onrender.com` timed out (`120s+`) because Aiven MySQL `mysql-3c5609a5-sanju-cbc6.a.aivencloud.com:16619` returned `NXDOMAIN` (`dns.google`) |
| **L (`feature/tejas-l-design`)** | `3ffcfc2` | `16` Vitest files (`46`), entry JS `-77.6%` gzip (`83.88 kB`), `14/14` Playwright Dark+Light+Axe (`360`/`768`/`1280` × `en`/`hi`/`te`) | Pushed to `origin/feature/tejas-l-design`; **not merged to `main`** per stop-on-unverified-live rule | Deployed in branch only |
| **M (`feature/tejas-m-features`)** | `6a482a3` | `175/175` Maven (`33` suites incl. `49` voice phrases & scheme workflow), `51/51` Vitest (`17` suites), `951` i18n keys (`0` err), `6/6` Pytest, `14/14` Playwright | Pushed to `origin/feature/tejas-m-features`; **not merged to `main`** | Deployed in branch only |
| **N (`feature/tejas-n-docs`)** | Updated at push | `9/9` `smoke-test.ps1`, real MySQL `8.0.44` `real-stack-qa.spec.js` (`1/1`, `1.4m`), `0` backend log leaks, Lighthouse `/` (`88`/`100`) & `/login` (`84`/`98`), `50`-conc load (`1,897` reqs, `0` 5xx) | Pushed to `origin/feature/tejas-n-docs`; **not merged to `main`** | Deployed in branch only |

---

## 2. Quality Bar Verification Summary (`Step 3`, Run Against Local MySQL `8.0.44` `ddl-auto=validate`)

| Quality Bar | Outcome | Measured Evidence |
| :--- | :--- | :--- |
| Backend Maven Suite (`.\mvnw.cmd -q test`) | **PASS** | `175/175` passed (`33` suites, `0` failures, `0` skipped) |
| Frontend Audit, Lint, Unit & Build | **PASS** | `951` i18n keys (`0` errors/`0` JSX hints), Oxlint `0` errors, Vitest `51/51` (`17` suites), Vite `324.07 kB` (`86.81 kB` gzip) entry |
| AI Service Pytest & Model Smoke | **PASS** | `6/6` pytest + `test_model.py` `Tomato___healthy` (`73.36%`, `38` classes) |
| Endpoint Security Inventory (`99` endpoints) | **PASS** | `EndpointInventoryAndSecurityTests`: asserts `RequestMappingHandlerMapping` == `99` documented routes, `401`/`403` RBAC, cross-farmer IDOR `403`/`404` |
| Real-Stack MySQL Browser QA (`real-stack-qa.spec.js`) | **PASS** | `1/1` (`1.4m`): Landing + theme toggle, reg policy, Onboarding Wizard skip, XSS farm, Crop Calendar, Scan+Grad-CAM+Explain+Offline Scan Queue replay, Spray/Voice/Schemes (`en`/`hi`/`te`), Loss+Offline Queue+Verify, 2-farmer Equipment/Pool, Expert & Admin (`0` console/page/4xx+/failed requests) |
| WCAG AA, Overflow & Theme Audit (`i18n-a11y.spec.js`) | **PASS** | `14/14` Playwright checks across Dark & Light themes, `360`/`768`/`1280`px × `en`/`hi`/`te`: `0` Axe serious/critical violations, `0` horizontal overflow |
| Backend Log Privacy Scan (`be-qa.log`) | **PASS** | `0` leaked passwords, JWT secrets, Bearer tokens, phone numbers, coordinates, or transcripts |
| Load Sanity (`50` concurrent × `30s`, `MySQL 8.0.44`) | **PASS** | `1,897` reqs (`63.2` req/s), **`0` 5xx**, **`0` non-2xx**, `p50=333.9ms`, `p95=1104.4ms`, `p99=11678.4ms` (initial Open-Meteo cache miss tail; warmed `p99=737.9ms`) |
| Lighthouse Mobile CLI (`vite preview`) | **MEASURED** | `/` **Perf `88`**, **A11y `100`**, `CLS 0` (`37 KiB` unused JS); `/login` **Perf `84`**, **A11y `98`**, `CLS 0.001` (`57 KiB` unused JS) |
| Local Stack Smoke Test (`smoke-test.ps1`) | **PASS** | `9/9` checks PASS on MySQL `8.0.44` port `3399` |

---

## 3. Verified Links Table (From `docs/LINKS.md`, Checked `2026-12-24 13:55 IST`)

| Resource | URL | Measured HTTP Status | Checked At (IST) |
| :--- | :--- | :--- | :--- |
| Live Web App (`/`, `/login`, `/register`, `/verify/SAMPLE-CHECK`, `/manifest.webmanifest`, `/sw.js`) | https://agrinexus-ai-frontend.vercel.app | **`200`** (`0` JS/asset errors) | `2026-12-24 13:55 IST` |
| Live AI Health (`MobileNetV2`, `38` classes, `14` crops) | https://agrinexus-ai-service-rf6v.onrender.com/health | **`200`** (`875ms`; `5/5` `/predict` `200`, `584–2220ms`) | `2026-12-24 13:53 IST` |
| Live Backend Health (`/api/health`) | https://backend-2-w4b0.onrender.com/api/health | **`TIMEOUT (0)`** | `2026-12-24 13:52 IST` |
| GitHub Repository | https://github.com/Sumitrayka08/AgriNexus-AI | **`200`** (`main` at `75e9497`, K–N on `feature/tejas-n-docs`) | `2026-12-24 13:32 IST` |

---

## 4. Exact Production State & Faculty Demo Instructions

- **GitHub `main`**: Commit `75e9497d6012a5e0555de3bbaa1ce5252ddbca44` (Phase K merged, GitHub Actions CI `success`). **Zero Flyway migrations added** (`V7` remains highest). Nothing was reverted because Phase K did not break production and `V7` schema stayed intact.
- **Unmerged Feature Branches on `origin`**: `origin/feature/tejas-l-design` (`3ffcfc2`), `origin/feature/tejas-m-features` (`6a482a3`), and `origin/feature/tejas-n-docs` (contains the complete K–N release candidate!).
- **Why Cloud Backend Timed Out**: `mysql-3c5609a5-sanju-cbc6.a.aivencloud.com` returns `NXDOMAIN` (powered off / paused on Aiven Cloud).
- **For Immediate Faculty Demo (Recommended Today)**: Run `powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1` in `C:\Users\rayka\Desktop\AgriNexus-AI-clean` on branch `feature/tejas-n-docs` to show every single K–N feature locally at `http://localhost:5173`.

---

## 5. Accounts Cleanup & Remaining Admin / Manual Checklist

1. **Production DB `livecheck+*@example.com` accounts** (once Aiven is resumed & `Step 1` cleanup is run as `ADMIN`): historical accounts from Phases G–J listed in previous report (`livecheck+7fbe68de@example.com`, `e2073dcf`, `f8960a07`, `5af38c9a`, `f5cfaff2`, `db43ec16`, `c0d67261`, `9569a560`). *(No new production throwaway accounts could be created today because Render backend timed out.)*
2. **Aiven Resume & Final Ship**: Resume/re-enable Aiven MySQL service in Aiven Console -> confirm `https://backend-2-w4b0.onrender.com/api/health` returns `200 UP` -> merge `feature/tejas-l-design` -> `feature/tejas-m-features` -> `feature/tejas-n-docs` sequentially into `main` -> run `scripts\verify-live-full.ps1`.
3. **Admin & Demo Checklist**:
   - Enter / verify real government scheme & MSP dates in `/admin/schemes` using `Verify & Activate`.
   - Test microphone voice input (Hindi & Telugu), GPS coordinates, camera capture, and mobile QR code on a physical phone.
   - Native-speaker review of Hindi & Telugu UI translations (`docs/i18n-review.csv`).
   - Record booth demo video and fill `[TO FILL]` team/roll-number/faculty-guide/stall fields in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md`.

---

## 6. What Could Not Be Verified

- **Live End-to-End Backend API Flows on Render (`Step 5` items 1, 3, 4, 6)**: Blocked because Aiven Cloud MySQL (`mysql-3c5609a5-sanju-cbc6.a.aivencloud.com`) returned `NXDOMAIN`, preventing `backend-2-w4b0.onrender.com` from responding.
- **Standalone CLI Lighthouse on Authenticated Routes (`/farmer/dashboard`, `/farmer/image-analysis`)**: Headless CLI Lighthouse redirects unauthenticated requests to `/login`; authenticated routes were verified via Playwright + Axe-Core (`0` WCAG AA serious/critical violations).
- **Real-World Field Crop Disease Accuracy (`evaluate.py`) & Live Paid Bhashini Keys (`BHASHINI_ENABLED=false`)**: No external field leaf dataset exists (`eval_data/` unpopulated), and physical-device Web Speech / offline radio testing remains manual.
