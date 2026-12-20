# AgriNexus AI — Phases G–J Production Release & Live Verification Report

**Timestamp (IST):** 2026-12-20 12:25 IST  
**Live Frontend:** https://agrinexus-ai-frontend.vercel.app  
**Live Backend:** https://backend-2-w4b0.onrender.com  
**Live AI Service:** https://agrinexus-ai-service-rf6v.onrender.com  
**GitHub Repository:** https://github.com/Sumitrayka08/AgriNexus-AI  
**Baseline before release (`LAST_GOOD`):** `70a63d2f9535e79d87f49b66a624d1dc20cfac88`

---

## 1. MySQL Verification Summary

| Check | Engine & Mode | Outcome | Details |
| :--- | :--- | :--- | :--- |
| **Fresh `V1`–`V7` + `prod` validate** | Temporary MySQL `8.0.44` (`127.0.0.1:3399/agrinexus_mig_test`, `SPRING_PROFILES_ACTIVE=prod`, `ddl-auto=validate`) | **PASS** | All 7 Flyway migrations succeeded (`success=1`); `25` application tables + `flyway_schema_history`; `GET /api/health` → `200 {"status":"UP"}` |
| **Upgrade path `V1`–`V4` → `V5`–`V7`** | Temporary MySQL `8.0.44` (`agrinexus_upgrade_test`, `prod` + `ddl-auto=validate`) | **PASS** | Applied `main` (`70a63d2`, `V1`–`V4`), then upgraded cleanly to `V5`–`V7` (`success=1`, `/api/health` `200`) |
| **Full checks against real MySQL `8.0.44`** | `mvnw test` + `scripts/smoke-test.ps1` + G/H/I E2E (`agrinexus_e2e_mysql`, `LOCAL_DB_MODE=mysql`, `ddl-auto=validate`) | **PASS** | Maven `118/118`; Smoke test `8/8`; Phase G (`voice=SPRAY_WINDOW`, `lowLiteracy=True`), Phase H (`LOSS-BD8C758C-C48` `FINAL`, `4577B %PDF`, `VERIFIED`), Phase I (`ACCEPTED`→`COMPLETED`, `5★`, pool `3000.0`) all persisted |
| **MySQL `8.4` local runtime note** | Official `dev.mysql.com` portal check | **8.4 NOT VERIFIED locally** | `dev.mysql.com` returned `403 Forbidden`; local runtime verification executed on installed MySQL `8.0.44`, and live `V5`–`V7` ran on Aiven MySQL `8.4` |
| **Temp instance cleanup** | `%TEMP%\agrinexus-mysql-check` & worktree | **DONE** | Temporary `mysqld.exe` stopped and temp directories deleted cleanly |

---

## 2. Step-by-Step Merge, CI & Live Production Table (`G` → `H` → `I` → `J`)

| Phase | Branch Merged | Merge Commit (`main`) | GitHub Actions CI | Render / Vercel Live Verification |
| :--- | :--- | :--- | :--- | :--- |
| **Pre-flight & `rollback` SQL** | `feature/tejas-j-polish-docs` | `6ce17cc` (on J) | N/A | Added exact reverse-order [`docs/rollback/V5-V7-rollback.sql`](rollback/V5-V7-rollback.sql); confirmed `ProdSafetyValidator` + production defaults require no new env secrets |
| **Phase G (Flyway `V5`)** | `feature/tejas-g-voice-spray-alerts` | `ebe5ee1d21d62f0460f118f12430cd1df0f55fd2` | **success** | `V5` live on Render; `/api/brief/today` (`200`), `/api/advice/spray-window` (`YELLOW`), `/api/voice/query` (`SPRAY_WINDOW`, provider `browser`), `/api/farmer/preferences` (`lowLiteracyMode=true`); Vercel `/farmer/today` (`200`, `hasPhaseG=True`) |
| **Phase H (Flyway `V6`)** | `feature/tejas-h-schemes-loss-verify` | `9f6d359fc11f39e90b60ea676410a8fb576396d3` | **success** | `V6` live on Render; `/api/schemes/matched` (`3` sample templates), `/api/msp` (`0` empty), loss draft → PNG upload → finalize (`LOSS-25216583-DF7`, `FINAL`) → `%PDF` (`4668` B) → unauth `/api/public/verify/LOSS-25216583-DF7` (`VERIFIED`, unknown ID `404`); Vercel `/farmer/schemes`, `/farmer/loss-report`, `/verify/SAMPLE-CHECK` (`200`, `hasPhaseH=True`) |
| **Phase I (Flyway `V7`)** | `feature/tejas-i-equipment-pooling` | `c6d7b2ac1d6bc3f5cc515a88fb2bf1bbb7d4bf41` | **success** | `V7` live on Render; `/api/admin/moderation/reports` (`401` unauth, `403` farmer); 2-farmer booking flow (`phoneBefore=''`, revealed after `ACCEPT`, `COMPLETED`, `5★`); harvest pool split (`1500.0 / 1500.0` INR); Vercel `/farmer/equipment`, `/admin/moderation` (`200`, `hasPhaseI=True`) |
| **Phase J (Polish & Docs)** | `feature/tejas-j-polish-docs` | `70bc22a46db0a62fd7858b5674b7b04962e94aca` | **success** | Backend `/api/health` (`UP`), AI `/health` (`healthy`, `38` classes), Vercel bundle `hasBackend2=True, hasPhaseJ=True`, all 10 routes (`/` through `/farmer/equipment`) returned `200` |
| **Security Invariants (all phases)** | `prod` profile on Render | Checked on G/H/I | CI green | Exact CORS `https://agrinexus-ai-frontend.vercel.app` allowed, `https://evil.example.com` rejected (`403`), `/swagger-ui/index.html` `404`, unauthenticated `/api/admin/analytics` `401`, `X-Request-Id` header present |

---

## 3. Draft Scheme Data & Live Screenshots

- **Official Scheme Reference Draft (`docs/DATA-DRAFTS/schemes-draft.json`):** Contains `8` Indian government central agricultural scheme drafts (`PM-KISAN`, `PMFBY`, `Soil Health Card`, `e-NAM`, `PMKSY`, `AIF`, `PM-KUSUM`, `PM-RKVY`) verified directly from `.gov.in` portals on `2026-12-20`, each flagged `"DRAFT_UNVERIFIED - confirm on the official portal before import"`. Unknown fields (`deadlineDate`, land caps) and `mspPrices` are explicitly `null` / empty `[]` — **not imported into production DB**.
- **Live Playwright Screenshots (`docs/screenshots/`):** Captured interactively against `https://agrinexus-ai-frontend.vercel.app`: `live-today-en.png`, `live-today-te.png`, `live-spray-window.png`, `live-voice.png`, `live-schemes.png`, `live-loss-report.png`, `live-equipment.png`.

---

## 4. Cleanup List — Throwaway Accounts Created in Production

Delete these throwaway probe farmer accounts as `ADMIN` (`/admin/users`) once ready (no passwords stored or printed anywhere):

- `livecheck+7fbe68de@example.com` (Phase G probe)
- `livecheck+e2073dcf@example.com` (Phase H probe)
- `livecheck+f8960a07@example.com` (Phase I probe #1)
- `livecheck+5af38c9a@example.com` (Phase I probe #2)
- `livecheck+f5cfaff2@example.com` (Phase I E2E owner)
- `livecheck+db43ec16@example.com` (Phase I E2E renter)
- `livecheck+c0d67261@example.com` (Screenshot attempt #1)
- `livecheck+9569a560@example.com` (Playwright live screenshot session)

---

## 5. Plain-English Risks & Remaining Items

1. **Throwaway `livecheck+*@example.com` test rows remain in Aiven production DB** until an `ADMIN` removes them via `/admin/users` (or SQL backup + cleanup), along with one sample `loss_reports`, one `equipment_listings` + `equipment_bookings`, and one `harvest_pools` entry created during live testing.
2. **MySQL 8.4 exact binary not run locally** because `dev.mysql.com` returned `403`; live Aiven `8.4` ran `V5`–`V7` in production with zero errors and local testing passed against MySQL `8.0.44`.
3. **What is `"supported, verified by automated tests"` (not exercised interactively on physical devices):**
   - Physical smartphone microphone speech capture (`en-IN`, `hi-IN`, `te-IN`) and OS screen-reader TTS playback
   - Airplane-mode IndexedDB offline scan/loss queue replay in field conditions
   - Live third-party Bhashini ULCA/Dhruva API calls (`BHASHINI_ENABLED=false` in production; deterministic En/Hi/Te keyword router active)
   - Real-world MobileNetV2 field accuracy (`eval_data/` not populated; trained on `38` PlantVillage lab classes)
   - Admin interactive UI pages (`/admin/evaluation`, `/admin/schemes`, `/admin/moderation`) — verified via Maven (`118`), Vitest (`45`), and Playwright/Axe (`10`), not logged in live as Admin.
4. **`[TO FILL]` placeholders** still remain in `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, and `docs/POSTER.md` for your student team names, roll numbers, department/year, stall number, and faculty guide.
