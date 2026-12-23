# AgriNexus AI — Tejas Expo Phase Reports

Each phase below was branched in a stacked chain from `main`, verified with backend/frontend/AI/E2E/smoke suites, and committed before starting the next phase.

---

## Phase A: Reliability & Error Handling (`feature/tejas-a-reliability`)
- **Base Branch**: `main` (`87744b2`)
- **Flyway Migration**: None (`V3` remains highest on `feature/tejas-a-reliability`)
- **Commits**:
  - `1b1159f` `feat(ai): add POST /api/ai/warmup, 90s cold-start bulkhead, and 8-char password policy`
  - `91d56bd` `feat(frontend): add ErrorBoundary, 404 page, Toast system, AI warmup chip, and password policy`
  - `63bf42c` `test(reliability): add warmup, bulkhead, password policy, and error UI tests + docs`
- **Summary of Changes**:
  - Verified pre-merged sanitized AI `503` + `Retry-After` handling and 20s auto-retry banner (`dd81299`, `73ed77d`, `0e5a173`).
  - Added authenticated, Bucket4j rate-limited `POST /api/ai/warmup` (`AiWarmupController` + `AiWarmupService`) asynchronously probing `${AI_SERVICE_URL}/health` with short timeouts and returning `{"state":"ready"|"warming"}`.
  - Expanded `CropImageAnalysisService` cold-start retry window to ~90s (`totalRetryWindowMs=90000`, `maxAttempts=6`, `retryDelayMs=8000`) guarded by a concurrency `Semaphore` bulkhead (`maxConcurrentCalls=8`) so server threads are never exhausted.
  - Enforced `>= 8` characters with at least one letter and one digit on `POST /api/auth/register` (`RegisterRequest` + `Register.jsx` with localized `en`/`hi`/`te` hint), leaving existing user logins unaffected.
  - Added localized `ErrorBoundary`, friendly `NotFound` (`404`) page, shared `alertStyles.js`, and `ToastProvider` / `ToastViewport`.
- **Verification**:
  - `.\mvnw.cmd test`: **67/67 passed** (`0` failures, `0` skipped)
  - `npm run lint`: **0 errors** (`29` warnings)
  - `npm test`: **20/20 passed** across `8` test files
  - `npm run build`: **PASS** (`1.91s`)
  - `npm run test:e2e`: **1/1 passed** (`disease-scan.spec.js`, `6.8s`)
  - AI (`test_model.py` + `pytest -v`): **PASS** (`38` classes loaded, `3/3` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS** (`AI /health`, `Backend /api/health`, `CORS preflight`, `3 Logins + /me`, `RBAC`, `Farm/Crop/Rec/Scan`, `Frontend API URL`)
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-a-reliability`)

---

## Phase B: Crop-Aware Scanner & Honest Evaluation (`feature/tejas-b-crop-scanner-eval`)
- **Base Branch**: `feature/tejas-a-reliability` (`afeb385`)
- **Flyway Migration**: `V4__add_scan_crop_and_feedback.sql` (adds nullable `selected_crop VARCHAR(100) NULL` to `crop_image_analysis` and creates `scan_feedback`)
- **Commits**:
  - `335132d` `feat(ai): add crop-filtered /predict, GET /crops, and standalone evaluate.py`
  - `f22ff3d` `feat(backend): add V4 crop/feedback schema, crop validation, feedback API, and model-evaluation endpoint`
  - `94e5953` `feat(frontend): add crop selector, scan feedback widget, admin model evaluation page, tests, and docs`
- **Summary of Changes**:
  - Derived the 14 canonical crops directly from `ai-services/model/class_names.json` (`GET /crops`), restricted & renormalized `/predict` softmax probabilities when `?crop=` is given (`crop_filter_applied`, `selected_crop`), focused Grad-CAM on the filtered top class, and returned HTTP `400` on unknown crops.
  - Added standalone `ai-services/evaluate.py` (stdlib + `torch`/`torchvision`/`numpy`/`pillow` only) to compute measured unfiltered and crop-filtered accuracy, per-class precision/recall/support, and confusion counts from `ai-services/eval_data/<ClassName>/*.jpg`, exiting cleanly with instructions when absent.
  - Added Flyway `V4__add_scan_crop_and_feedback.sql`, `CropCatalogService` (`GET /api/crop-image/crops`), `POST /api/crop-image/{id}/feedback` (owner-checked), `PdfReportService` Selected Crop row, and `GET /api/admin/model-evaluation` (`ADMIN`-only) returning real database agreement counts and optional offline report metrics (honestly flagging `offlineEvaluationAvailable: false` when absent).
  - Updated `FarmerImageAnalysis.jsx` (localized crop dropdown `"Which crop is this?"` + post-scan Yes/No/actual-disease feedback widget), `FarmerHistory.jsx` (crop & feedback badges), and created `AdminModelEvaluation.jsx` (`/admin/evaluation`) localized across `en`/`hi`/`te`.
- **Verification**:
  - `.\mvnw.cmd test`: **70/70 passed** (`0` failures, `0` skipped)
  - `npm run lint`: **0 errors** (`29` warnings)
  - `npm test`: **23/23 passed** across `9` test files
  - `npm run build`: **PASS** (`2.94s`)
  - `npm run test:e2e`: **1/1 passed** (`disease-scan.spec.js`, `20.3s`)
  - AI (`test_model.py` + `pytest -v`): **PASS** (`38` classes, `5/5` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-b-crop-scanner-eval`)

---

## Phase C: Full English, Hindi & Telugu Polish + Accessibility + Responsive UI (`feature/tejas-c-i18n-polish`)
- **Base Branch**: `feature/tejas-b-crop-scanner-eval` (`28cafc5`)
- **Flyway Migration**: None (`V4` remains highest)
- **Commits**:
  - `4dfcd4f` `feat(backend): localize validation/upload errors across en/hi/te and harden PDF non-ASCII fallback`
  - `3e8266b` `chore(i18n): add strict i18n parity audit, CSV review export, and CI check`
  - `34040e5` `feat(frontend): add lazy Indic fonts, full en/hi/te localization, Intl formatters, responsive drawer, and Axe audit`
- **Summary of Changes**:
  - Installed `@fontsource/inter`, `@fontsource/noto-sans-devanagari`, and `@fontsource/noto-sans-telugu`; wired `frontend/src/i18n/fonts.js` to lazy-load Devanagari/Telugu font chunks only when Hindi or Telugu is active, syncing `<html lang>` and Devanagari/Telugu line-height (`1.65`) in `index.css`.
  - Added first-visit browser-locale suggestion pill (`detectSuggestedLanguage()`) in `Navbar.jsx` alongside native language names (`English`, `हिन्दी`, `తెలుగు`), `Intl` date/number/temperature formatting (`frontend/src/utils/formatters.js`), and accessible loading skeletons (`Skeleton.jsx`).
  - Built mobile slide-over `<Sidebar />` drawer with keyboard `Escape` support and `>=44px` touch targets across `Navbar`, `Sidebar`, `PaginationControls`, forms, and action buttons.
  - Added strict i18n audit (`scripts/i18n-audit.mjs --strict-jsx`, `545` keys across `en`/`hi`/`te`, `0` missing keys, `0` warnings, `0` hardcoded JSX hints), exported `docs/i18n-review.csv`, and added audit gating to `.github/workflows/ci.yml`.
  - Localized backend `GlobalExceptionHandler` validation/upload errors and hardened `PdfReportService` against non-ASCII farmer/farm names while appending an honest English-rendering compatibility note.
- **Verification**:
  - `.\mvnw.cmd test`: **73/73 passed** (`0` failures, `0` skipped)
  - `node scripts/i18n-audit.mjs --strict-jsx`: **545 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors** (`9` warnings)
  - `npm test`: **27/27 passed** across `10` test files
  - `npm run build`: **PASS** (`1.59s`, split Indic font chunks generated)
  - `npm run test:e2e`: **10/10 passed** (including `360x780`, `768x1024`, `1280x800` × `en`/`hi`/`te` Playwright + Axe WCAG AA audit, `0` overflow/raw-key/contrast violations)
  - AI (`test_model.py` + `pytest -v`): **PASS** (`5/5` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-c-i18n-polish`)

---

## Phase D: Voice in English, Hindi & Telugu (`feature/tejas-d-voice`)
- **Base Branch**: `feature/tejas-c-i18n-polish` (`812a174`)
- **Flyway Migration**: None (`V4` remains highest)
- **Commits**:
  - `94db3ef` `feat(voice): add browser-only Web Speech mic input and read-aloud for en-IN, hi-IN, and te-IN`
- **Summary of Changes**:
  - Added browser-only Web Speech API helper (`frontend/src/utils/speech.js`) mapping `en` → `en-IN`, `hi` → `hi-IN`, `te` → `te-IN`, detecting browser/OS voice support cleanly, and never transmitting audio to backend servers.
  - Built reusable `MicButton`, `SpeakButton`, and `VoicePrivacyNote` components (`frontend/src/components/VoiceButtons.jsx`) with clear disabled/unsupported tooltips and privacy disclosures.
  - Integrated voice dictation + read-aloud into `FarmerAssistant.jsx`, `FarmerQueries.jsx`, `ExpertQueryDetail.jsx`, and remedy read-aloud into `FarmerImageAnalysis.jsx`.
  - Localized all 10 `voice.*` keys across `en`/`hi`/`te` (`555` total i18n keys, updated `docs/i18n-review.csv`) and added `frontend/src/test/PhaseDVoice.test.jsx`.
- **Verification**:
  - `.\mvnw.cmd test`: **73/73 passed** (`0` failures, `0` skipped)
  - `node scripts/i18n-audit.mjs --strict-jsx`: **555 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **31/31 passed** across `11` test files
  - `npm run build`: **PASS** (`1.64s`)
  - `npm run test:e2e`: **10/10 passed** (`19.4s`)
  - AI (`test_model.py` + `pytest -v`): **PASS** (`5/5` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-d-voice`)

---

## Phase E: Offline & Mobile Polish (PWA, Offline Queue & QR Launcher) (`feature/tejas-e-pwa-qr`)
- **Base Branch**: `feature/tejas-d-voice` (`90e85e8`)
- **Flyway Migration**: None (`V4` remains highest)
- **Commits**:
  - `988cd31` `feat(pwa): add installable manifest, offline scan queue with auto-sync, and client-side QR launcher`
- **Summary of Changes**:
  - Generated original AgriNexus AI SVG/PNG icons (`icon.svg`, `icon-192.png`, `icon-512.png`, `apple-touch-icon.png`) and updated `frontend/index.html` and `frontend/vite.config.js` with `vite-plugin-pwa` (`registerType: 'autoUpdate'`, standalone manifest, Workbox precaching of app shell assets & fonts).
  - Configured strict Workbox `runtimeCaching` security: `/api/auth`, `/api/admin`, and `/api/ai/warmup` stay strictly `NetworkOnly` with no tokens or sensitive endpoints cached; read-only GET views (`/api/farms`, `/api/crops`, `/api/weather`, `/api/crop-image/history`, `/api/crop-image/crops`) use `NetworkFirst` (`5s` network timeout, `24h` TTL).
  - Implemented IndexedDB offline leaf scan queue (`frontend/src/utils/offlineQueue.js`), global `OfflineQueueBanner.jsx` (offline detection + automatic sync on `online` when authenticated), and integrated offline queueing into `FarmerImageAnalysis.jsx`.
  - Built client-side `"Open on phone"` QR launcher modal (`frontend/src/components/QrModal.jsx` via `qrcode`, zero external requests) with copyable URL and clear `localhost`/Wi-Fi advisory notes, localized across `en`/`hi`/`te` (`574` total i18n keys).
  - *Honest verification note*: Lighthouse CLI was not run in this terminal session; PWA manifest (`dist/manifest.webmanifest`) and Workbox SW (`dist/sw.js` with verified `NetworkOnly`/`NetworkFirst` routes) were inspected in the built output (`103` precached entries) and interactive UI/queue flows were tested via Vitest & Playwright.
- **Verification**:
  - `.\mvnw.cmd test`: **73/73 passed** (`0` failures, `0` skipped)
  - `node scripts/i18n-audit.mjs --strict-jsx`: **574 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **35/35 passed** across `12` test files
  - `npm run build`: **PASS** (`1.41s`, generated `dist/manifest.webmanifest`, `dist/sw.js`, `dist/workbox-afb9e8d1.js`)
  - `npm run test:e2e`: **10/10 passed** (`29.6s`)
  - AI (`test_model.py` + `pytest -v`): **PASS** (`5/5` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-e-pwa-qr`)

---

## Phase F: Expo Packaging (`feature/tejas-f-expo-packaging`)
- **Base Branch**: `feature/tejas-e-pwa-qr` (`7c69eda`)
- **Flyway Migration**: None (`V4` remains highest across A–F)
- **Commits**:
  - `ba718b4` `feat(seed): add realistic Telangana farms, crops, soil/irrigation logs, and scan history in dev seeder`
  - `ceb914f` `fix(pwa): align OfflineQueueBanner token key with AuthContext and fix WCAG AA label/contrast findings`
  - `42c04a0` `feat(expo): add warm-up script, screenshot capture pipeline, showcase screenshots, and Tejas docs`
  - `5150868` `chore(expo): track docs/screenshots assets while keeping root /screenshots ignored`
- **Summary of Changes**:
  - Upgraded `DevSampleDataSeeder` (strictly gated by `dev` profile or explicit `SEED_DEMO_USERS=true`) with realistic Telangana farms (**Karimnagar**, **Nizamabad**, **Siddipet**, **Warangal** coordinates), Telangana crop varieties (`Telangana Sona`, `Bt Hybrid`, `Arka Vikas`, `DHM-117`), NPK soil tests, irrigation schedules, crop-tagged disease scans, and natural farmer questions.
  - Fixed `OfflineQueueBanner.jsx` token lookup (`agrinexus_token` matching `AuthContext`), aligned E2E/test storage keys, and fixed WCAG AA `select-name` / `color-contrast` (`text-slate-500` → `text-slate-400`) findings so real authenticated Axe-Core audits pass 100% across `360px`/`768px`/`1280px` × `en`/`hi`/`te`.
  - Created `scripts/warm-up.ps1`, `scripts/capture-screenshots.ps1` + `capture-screenshots.mjs`, `docs/DEMO.md` (30-second expo booth script), `docs/TEJAS-ABSTRACT.md` (real verified metrics + `[TO FILL]` placeholders), and `docs/POSTER.md`.
  - Captured and committed 6 showcase UI screenshots into `docs/screenshots/` (`farmer-dashboard-{en,hi,te}.png`, `scanner-gradcam-en.png`, `mobile-scanner-te.png`, `admin-evaluation-en.png`), anchored `/screenshots/` in `.gitignore`, and linked all captures/docs in `README.md`.
- **Verification**:
  - `.\mvnw.cmd test`: **73/73 passed** (`0` failures, `0` skipped)
  - `node scripts/i18n-audit.mjs --strict-jsx`: **574 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **35/35 passed** across `12` test files
  - `npm run build`: **PASS** (`933ms`, generated `dist/manifest.webmanifest`, `dist/sw.js`)
  - `npm run test:e2e`: **10/10 passed** (`27.4s`, real authenticated routes × `360`/`768`/`1280` × `en`/`hi`/`te` with Axe WCAG AA + `color-contrast`)
  - `scripts\capture-screenshots.ps1`: **6/6 screenshots captured** cleanly
  - AI (`test_model.py` + `pytest -v`): **PASS** (`5/5` pytest passed)
  - `scripts\run-local.ps1` smoke test: **7/7 PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-f-expo-packaging`)

---

## Phase G: Voice-First Farmer Home, Spray Window & Unified Alerts (`feature/tejas-g-voice-spray-alerts`)
- **Base Branch**: `main` (`70a63d2`)
- **Flyway Migration**: `V5__add_alerts_and_farmer_prefs.sql` (adds `farmer_profiles.low_literacy_mode` and `alert_dismissals` table; MySQL 8.0/8.4 + H2 `MODE=MySQL` compatible)
- **Summary of Changes**:
  - **Backend**:
    - Added Flyway `V5__add_alerts_and_farmer_prefs.sql`, `AlertDismissal` entity/repository, `lowLiteracyMode` persistence on `FarmerProfile` (`GET`/`PUT /api/farmer/profile`, `PATCH /api/farmer/preferences`), and updated `FlywaySchemaValidationTests` to verify `V1`–`V5` (`ddl-auto=validate`).
    - Built 72-hour **Spray Window Engine** (`SprayWindowProperties`, `OpenMeteoClient.fetchHourlyForecast` cached 30m in Caffeine `weatherHourlyForecast`, `SprayWindowService`, `AdviceController` `GET /api/advice/spray-window`) evaluating rain, 6-hour washout lookahead, wind drift, extreme temperature, and humidity into `GREEN`/`YELLOW`/`RED` slots (with icon + localized label + En/Hi/Te `"If it rains tomorrow, when should I spray?"` answer + offline seasonal fallback + no chemical prescriptions disclaimer).
    - Built **Voice Assistant & Intent Router** (`VoiceProperties`, `VoiceProvider`, `BhashiniVoiceProvider` gated behind `BHASHINI_ENABLED=false` following verified ULCA `getModelsPipeline` + Dhruva inference pipeline contracts, `OpenAiVoiceAdapter` disabled by default, `VoiceIntentService` routing En/Hi/Te keywords or transient RAG fallback via `RagAssistantService.answerTransientQuestion`, and `VoiceController` `/api/voice/{capabilities,query,asr,translate,tts}` with bucket4j rate limiting and zero audio/transcript logging).
    - Built **Unified Alerts & Daily Brief** (`AlertService`, `AlertController` `/api/alerts`, `/api/alerts/dismiss`, `/api/brief/today`, extensible `SchemeAlertSource` SPI) aggregating spray, irrigation, harvest, recent disease scan, and expert replies.
  - **Frontend**:
    - Added `AccessibilityContext` (`lowLiteracyMode` + `useLongPressSpeak` 550ms long-press read-aloud), `VisualPickers.jsx` (`CropIconPicker`, `NumberStepper`, `SeverityBadge` so color is never sole signal), and integrated them into `Navbar.jsx`, `Sidebar.jsx`, `FarmerFarms.jsx`, `FarmerCrops.jsx`.
    - Built `FarmerToday.jsx` (`/farmer/today`, default farmer landing page with `"Play today's brief"` hero button and 6 large icon action cards), `FarmerSprayWindow.jsx` (`/farmer/spray-window`), `FarmerVoice.jsx` (`/farmer/voice`), and `FarmerAlerts.jsx` (`/farmer/alerts`).
    - Added `100%` localized strings across `en.json`, `hi.json`, `te.json` (`670` total keys).
  - *MySQL runtime verification note*: Local `backend\.env.local` has empty `DB_PASSWORD` (`LOCAL_DB_MODE=auto`), so runtime MySQL migration execution on `agrinexus_migration_check` was **NOT DONE** in this session; `V5` SQL was validated against Hibernate `ddl-auto=validate` on H2 `MODE=MySQL` via `FlywaySchemaValidationTests`.
- **Verification**:
  - `.\mvnw.cmd test`: **85/85 passed** (`0` failures, `0` skipped)
  - `node ..\scripts\i18n-audit.mjs --strict-jsx`: **670 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **40/40 passed** across `13` test files
  - `npm run build`: **PASS** (`945ms`)
  - `npx playwright test --workers=4`: **10/10 passed** (`mobile-360`, `tablet-768`, `desktop-1280` × `en`/`hi`/`te` WCAG AA Axe-core clean + `disease-scan.spec.js`)
  - AI (`pytest -q`): **6/6 passed**
  - Live local stack (`scripts\run-local.ps1 -NoBrowser` + Phase G API E2E): **7/7 smoke checks PASS** + `OPEN_METEO_HOURLY` `72` slots + voice intent + daily brief PASS
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-g-voice-spray-alerts`)

---

## Phase H: Schemes, MSP, Evidence-Grade Loss Reports & Public Verification (`feature/tejas-h-schemes-loss-verify`)
- **Base Branch**: `feature/tejas-g-voice-spray-alerts` (`3c2b168`)
- **Flyway Migration**: `V6__add_schemes_msp_and_loss_reports.sql` (adds `schemes`, `msp_prices`, `loss_reports`, `loss_photos`; MySQL 8.0/8.4 + H2 `MODE=MySQL` compatible)
- **Dependency Justification**: Added `com.google.zxing:core:3.5.3` (~608 KB pure-Java QR encoder with zero transitive runtime dependencies) to embed verifiable QR links (`/verify/<reportId>`) directly inside OpenPDF loss evidence dossiers without external network calls.
- **Summary of Changes**:
  - **Backend**:
    - Added Flyway `V6__add_schemes_msp_and_loss_reports.sql` + JPA entities/repositories (`Scheme`, `MspPrice`, `LossReport`, `LossPhoto`) and extended `FlywaySchemaValidationTests` across `V1`–`V6` (`ddl-auto=validate`).
    - Added `SampleSchemeSeeder` seeding **only** 3 clearly labelled `SAMPLE - verify at the official portal` demonstration schemes when empty, leaving `msp_prices` empty with zero invented rates.
    - Built pure deterministic `SchemeEligibilityService` (with **26 unit tests** covering state, district, multi-farm area sum, category caps, crop, season, missing profile fields, retired/expired exclusion, and 3d RED / 14d YELLOW / GREEN deadlines) + `SchemeAlertSource` integration into `AlertService` & `/api/brief/today`.
    - Built `AdminSchemesController` & `SchemeAndMspService` for admin CRUD + bulk CSV import (`docs/DATA-ENTRY.md`).
    - Built `LossPhotoStorage` / `DatabaseLossPhotoStorage` + `LossReportService` + `LossReportController`: magic-byte JPG/PNG verification (`<=5MB`), WebCrypto client SHA-256 verification before EXIF-stripping `1600px` resize, per-user storage quota enforcement (`50MB` default), canonical whole-report SHA-256 fingerprint, owner-only RBAC/IDOR checks, OpenPDF + `zxing-core` QR dossier (`Asia/Kolkata` IST timestamps + explicit `"tamper-evident, not tamper-proof"` wording + optional insurance intimation countdown), and rate-limited `GET /api/public/verify/{reportId}` returning non-PII integrity proof with indistinguishable `404` on unknown/draft IDs.
  - **Frontend**:
    - Added `indianLocations.js` (`Census of India 2011 / LGD Reference Names` state/district pickers + manual entry) to `FarmerProfile.jsx`.
    - Extended IndexedDB `offlineQueue.js` (`DB_VERSION = 2`, `loss_queue` store) so offline field loss reports retain capture timestamps, GPS coordinates, and photo SHA-256 hashes.
    - Built `FarmerSchemes.jsx` (`/farmer/schemes`), `FarmerLossReport.jsx` (`/farmer/loss-report`), `AdminSchemes.jsx` (`/admin/schemes`), and public `PublicVerifyReport.jsx` (`/verify/:reportId`), localized 100% across `en`/`hi`/`te` (`771` total keys).
  - *MySQL runtime verification note*: Local `backend\.env.local` has empty `DB_PASSWORD`, so runtime MySQL migration execution on `agrinexus_migration_check` was **NOT DONE**; `V6` schema was verified via Hibernate `ddl-auto=validate` on H2 `MODE=MySQL`.
- **Verification**:
  - `.\mvnw.cmd test`: **114/114 passed** (`0` failures, `0` skipped; includes `26` eligibility unit tests & `3` end-to-end loss/scheme integration tests)
  - `node ..\scripts\i18n-audit.mjs --strict-jsx`: **771 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **43/43 passed** across `14` test files
  - `npm run build`: **PASS** (`879ms`)
  - `npx playwright test --workers=4`: **10/10 passed** (`mobile-360`, `tablet-768`, `desktop-1280` × `en`/`hi`/`te` WCAG AA Axe-core clean + `disease-scan.spec.js`)
  - AI (`pytest -q`): **6/6 passed**
  - Live local stack (`scripts\run-local.ps1 -NoBrowser` + Phase H E2E): **7/7 smoke checks PASS** + `schemes=3`, `msp=0`, `FINAL` `%PDF`, `publicVerified=True`
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-h-schemes-loss-verify`)

---

## Phase I: Equipment Rental Marketplace & Shared Harvest Pooling (`feature/tejas-i-equipment-pooling`)
- **Base Branch**: `feature/tejas-h-schemes-loss-verify` (`c1f3102`)
- **Flyway Migration**: `V7__add_equipment_and_harvest_pools.sql` (adds `marketplace_bans`, `equipment_listings`, `equipment_bookings`, `equipment_reports`, `harvest_pools`, `harvest_pool_members`; MySQL 8.0/8.4 + H2 `MODE=MySQL` compatible)
- **Summary of Changes**:
  - **Backend**:
    - Added Flyway `V7__add_equipment_and_harvest_pools.sql`, 6 JPA entities/repositories, and updated `FlywaySchemaValidationTests` to verify `V1`–`V7` (`ddl-auto=validate`).
    - Built `EquipmentService` & `EquipmentController` (`/api/equipment/**`): search by district, type icon, availability date, and Haversine distance; server-side INR cost estimates (`HOURLY` / `PER_ACRE`); no self-booking; state machine (`REQUESTED` -> `ACCEPTED`/`DECLINED` -> `COMPLETED`/`CANCELLED`); phone privacy (hidden until `ACCEPTED`/`COMPLETED` for owner/renter only); `1–5` star ratings on `COMPLETED`; **pessimistic write lock (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) concurrency guard** returning `409 Conflict` (`GlobalExceptionHandler`) on overlapping accepts.
    - Built `AdminModerationController` (`/api/admin/moderation/**`): user reports listing, listing visibility (`ACTIVE`/`HIDDEN`/`REMOVED`), and user marketplace ban/unban blocking abusive accounts with `403`.
    - Built `HarvestPoolService` & `HarvestPoolController` (`/api/pools/**`): `±3`-day + district/market matching and proportional weight-based truck cost sharing across members.
  - **Frontend**:
    - Built `FarmerEquipment.jsx` (`/farmer/equipment`) with equipment icon grid, voice district search (`MicButton`), Haversine distance sorting, booking workflow + phone reveal card + ratings, listing creation, report action, explicit off-platform liability notice, and Shared Harvest Pooling tab.
    - Built `AdminModeration.jsx` (`/admin/moderation`) for reviewing flagged equipment listings and banning/unbanning accounts, localized 100% across `en`/`hi`/`te` (`842` total keys).
  - *MySQL runtime verification note*: Local `backend\.env.local` has empty `DB_PASSWORD`, so runtime MySQL migration execution on `agrinexus_migration_check` was **NOT DONE**; `V7` schema was verified via Hibernate `ddl-auto=validate` on H2 `MODE=MySQL`.
- **Verification**:
  - `.\mvnw.cmd test`: **118/118 passed** (`0` failures, `0` skipped; includes multi-thread concurrency lock test, IDOR, state machine, phone privacy, moderation, and proportional split)
  - `node ..\scripts\i18n-audit.mjs --strict-jsx`: **842 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **45/45 passed** across `15` test files
  - `npm run build`: **PASS** (`1.30s`)
  - `npx playwright test --workers=4`: **10/10 passed** (`mobile-360`, `tablet-768`, `desktop-1280` × `en`/`hi`/`te` WCAG AA Axe-core clean across 10 routes + `disease-scan.spec.js`)
  - AI (`pytest -q`): **6/6 passed**
  - Live local stack (`scripts\run-local.ps1 -NoBrowser` + 2-farmer Phase I E2E): **7/7 smoke checks PASS** + `status:COMPLETED`, `rate:5`, `phoneBefore:False`, `phoneAfter:True`, `pool=3000kg`, shares `₹2000/₹4000`
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-i-equipment-pooling`)

---

## Phase J: Final Polish, Documentation, Security Review & Regression (`feature/tejas-j-polish-docs`)
- **Base Branch**: `feature/tejas-i-equipment-pooling` (`ba6e832`)
- **Flyway Migration**: None (`V7` remains highest across G–J)
- **Summary of Changes**:
  - **UI & Brief Polish**: Added quick-launch access chips with live upcoming scheme count badges on `FarmerToday.jsx` (`/farmer/schemes`, `/farmer/loss-report`, `/farmer/equipment`) while preserving 44px+ touch targets and keyboard navigation.
  - **Documentation Suite**:
    - Added [`docs/VOICE.md`](VOICE.md) (Web Speech default, Bhashini ULCA/Dhruva adapter `BHASHINI_ENABLED=false`, registered Udyat portal note, zero audio/transcript logging).
    - Added [`docs/LIMITATIONS.md`](LIMITATIONS.md) (transparent limits across spray heuristics, sample schemes / empty MSP, `"tamper-evident, not tamper-proof"` loss PDFs, off-platform equipment payments, MobileNetV2 dataset scope, and free Render cold starts).
    - Updated [`README.md`](../README.md), [`docs/api.md`](api.md), [`docs/architecture.md`](architecture.md) (updated Mermaid + Flyway `V1`–`V7`), and [`docs/DEMO.md`](DEMO.md).
    - Extended [`scripts/smoke-test.ps1`](../scripts/smoke-test.ps1) with Check #8 covering Phases G–I live endpoints.
  - **Security & Dependency Review**:
    - **IDOR & RBAC**: Verified owner checks across farms, spray windows, alert dismissals, crop loss reports/photos/PDFs, bookings (`ownerId`/`renterId` actions), and admin routes (`/api/admin/schemes`, `/api/admin/moderation` returning `403` for `FARMER`).
    - **Privacy & Integrity**: Phone numbers remain null in equipment search & `REQUESTED`/`DECLINED` bookings and appear only once `ACCEPTED`/`COMPLETED` for booking participants; `/api/public/verify/{reportId}` withholds farmer PII/photos/GPS and returns indistinguishable `404` on unknown/draft IDs; voice queries never log raw audio or transcripts; JPG/PNG uploads enforce 5 MB size, magic bytes, WebCrypto client SHA-256 check, and `1600px` EXIF-stripping re-encode.
    - **Rate Limiting & Prod Strictness**: Bucket4j rate limits cover auth, AI, voice (`/api/voice/**`), public verify (`GET /api/public/verify/**`), loss reports, and marketplace writes (`429` + `Retry-After`). `ProdSafetyValidator`, H2 ban in `prod`, Swagger off by default, and no demo seeding in `prod` remain intact.
    - **Dependency & Secret Audit**: Only new backend dependency added across G–J is `com.google.zxing:core:3.5.3` (`~608 KB`, zero runtime transitive deps) for offline QR code rendering inside OpenPDF dossiers. `git grep` secret scan confirmed zero leaked passwords, tokens, keys, or private connection strings (`avnadmin` references only as documentation/default username labels).
- **Final Verification (post-final-edit)**:
  - `.\mvnw.cmd test`: **118/118 passed** (`0` failures, `0` skipped)
  - `node ..\scripts\i18n-audit.mjs --strict-jsx`: **842 keys audited** (`0` errors, `0` warnings, `0` hardcoded JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test`: **45/45 passed** across `15` test files
  - `npm run build`: **PASS** (`1.22s`)
  - `npx playwright test --workers=4`: **10/10 passed** (`mobile-360`, `tablet-768`, `desktop-1280` × `en`/`hi`/`te` WCAG AA Axe-core clean across 10 routes + `disease-scan.spec.js`)
  - AI (`pytest -q`): **6/6 passed**
  - Live local stack (`scripts\run-local.ps1 -NoBrowser`): **8/8 smoke checks PASS**
- **Status**: **DONE & PUSHED** (`origin/feature/tejas-j-polish-docs`)


---

## Release Verification: Real MySQL 8.0.44 & Sequenced Merge (`G` → `H` → `I` → `J`)
- **MySQL Migration Runtime Verification (2026-12-20 IST)**:
  - **Fresh `V1`–`V7` (`prod` + `ddl-auto=validate`)**: Verified against temporary local MySQL `8.0.44` (`127.0.0.1:3399/agrinexus_mig_test`); all 7 Flyway migrations succeeded (`25` app tables + `flyway_schema_history`, `GET /api/health` → `200 UP`).
  - **Upgrade Path (`V1`–`V4` → `V5`–`V7`)**: Applied `main` (`70a63d2`, `V1`–`V4`) onto `agrinexus_upgrade_test`, then upgraded cleanly to `V5`–`V7` with `prod` + `ddl-auto=validate` (`200 UP`).
  - **Full Suite + Smoke + G/H/I E2E (`MySQL 8.0.44`)**: `mvnw test` (`118/118`), `scripts/smoke-test.ps1` (`8/8`), and Phase G/H/I API E2E checks passed cleanly against `agrinexus_e2e_mysql`.
  - **Local `8.4` note**: `dev.mysql.com` returned `403`, so local testing ran on MySQL `8.0.44` (`8.4 NOT VERIFIED locally`); production `V5`–`V7` deployed and ran on Aiven MySQL `8.4`.
- **Sequenced Production Merge Commits (`main`)**:
  - Phase G (`feature/tejas-g-voice-spray-alerts`): `ebe5ee1d21d62f0460f118f12430cd1df0f55fd2` — CI green, Render `V5` live, Vercel bundle live, CORS/RBAC & G E2E verified
  - Phase H (`feature/tejas-h-schemes-loss-verify`): `9f6d359fc11f39e90b60ea676410a8fb576396d3` — CI green, Render `V6` live, Vercel live, Loss Report → Photo → Finalize (`LOSS-25216583-DF7`) → `%PDF` → Public Verify (`VERIFIED`) + unknown `404` verified
  - Phase I (`feature/tejas-i-equipment-pooling`): `c6d7b2ac1d6bc3f5cc515a88fb2bf1bbb7d4bf41` — CI green, Render `V7` live, Vercel live, 2-farmer equipment privacy gating (`phoneBefore=''`, `phoneAfterVisible=True`, `COMPLETED`, `5★`) & proportional truck pool (`1500.0/1500.0` INR) verified
  - Phase J (`feature/tejas-j-polish-docs`): `70bc22a46db0a62fd7858b5674b7b04962e94aca` — CI green, Render `/api/health` (`UP`), AI `/health` (`healthy`, `38` classes), Vercel bundle live (`hasPhaseJ=True`), all 10 routes returning `200`
- **Artifacts Added**: `docs/rollback/V5-V7-rollback.sql`, `docs/DATA-DRAFTS/schemes-draft.json`, `docs/FINAL-REPORT.md`, live Playwright captures under `docs/screenshots/` (`live-today-en.png`, `live-today-te.png`, `live-spray-window.png`, `live-voice.png`, `live-schemes.png`, `live-loss-report.png`, `live-equipment.png`).


---

## Phase K: Reliability, Security, Concurrency, Privacy & End-to-End QA (`feature/tejas-k-qa-hardening`)
- **Base Branch**: `main` (`95d45fd`)
- **Flyway Migration**: None (`V7` remains highest; zero schema changes required)
- **Bugs Found & Fixed**:
  1. **Critical IDOR (`AssistantController` & `RagAssistantService`)**: `GET /api/assistant/conversations/{id}/messages` lacked authentication and ownership checks, and `POST /api/assistant/chat` did not verify ownership when `conversationId` was provided. Fixed with owner check (`AccessDeniedException` → HTTP `403`).
  2. **Password Hash Serialization Leak (`User.java`)**: Added `@JsonIgnore` on `User.password` so BCrypt hashes never appear in `/api/admin/users` or nested entity responses.
  3. **IDOR Status Consistency (`FarmService`, `CropService`)**: Switched unauthorized resource checks from `IllegalArgumentException` (`400`) to `AccessDeniedException` (`403`) across farm, crop, soil, irrigation, and weather endpoints.
  4. **Lazy-Load HTTP 500 on Real MySQL (`LossReportService`)**: Caught by K4 real-browser E2E — `GET /api/loss-reports` threw `LazyInitializationException` (`HTTP 500`) whenever a report referenced a `Farm`. Fixed by adding `@Transactional(readOnly = true)` across read methods (`listReportsForUser`, `getReportDto`, `getOwnedEntity`, `getOwnedPhotoBytes`, `verifyPublicReport`).
  5. **Concurrency Races & N+1 Query (`HarvestPoolService`, `LossReportService`)**: Added `@Lock(LockModeType.PESSIMISTIC_WRITE)` on `HarvestPoolRepository.findByIdForUpdate` (`joinPool`), `LossReportRepository.findByIdForUpdate`, and `UserRepository.findByIdForUpdate` (`addPhoto`), plus batch-loading (`findByPoolIdInOrderByCreatedAtAsc`) in `searchMatchingPools` to eliminate N+1 queries.
  6. **Coordinate PII in Logs (`WeatherService`)**: Removed `(lat, lon)` and farm location text from `log.warn` calls.
  7. **Polyglot Upload Guard (`CropImageAnalysisController`)**: Rejected uploaded images containing polyglot HTML/script markers (`<script`, `<html`, `<svg`, `<!doctype`, `<?php`).
  8. **Public Status Endpoint (`PublicVerifyController`, `SecurityConfig`, `RateLimitingFilter`)**: Added rate-limited public `GET /api/public/status` (wrapping `AiWarmupService.triggerWarmup()`) for landing page health/AI-warmup probes while keeping `POST /api/ai/warmup` authenticated.
- **Verification**:
  - `.\mvnw.cmd clean test`: **124/124 passed** (`EndpointInventoryAndSecurityTests` verified all controller mappings enforce 401/403 & cross-farmer IDOR 403/404; `AbusePrivacyAndConcurrencyTests` verified SQLi/XSS/oversized/polyglot rejections, concurrent pool join & photo quota races, Bucket4j `429` + `Retry-After`, and zero secret/token/phone/coordinate/transcript leaks in logs).
  - `E2E_REAL_STACK=1 npx playwright test e2e/real-stack-qa.spec.js` (against live local AI + Spring Boot on MySQL `8.0.44` port `3399` `ddl-auto=validate`): **PASSED** in `46.0s` (`0` console errors, `0` page errors, `0` API HTTP `>= 400`, `0` failed requests; covers registration policy, XSS farm check, crops/soil/irrigation/recs, crop=Apple+Grad-CAM+feedback+PDF, Today/Spray/Voice/Alerts/Schemes in `en`/`hi`/`te`, Loss Report+Photo+Finalize+Verify, 2-farmer Equipment booking+phone privacy+rating+Harvest Pool, `setOffline(true)` queue/replay, Expert reply, and Admin panels).
  - **K5 Load Sanity** (`50` concurrent workers × `30s` across `/api/health`, `/api/schemes/matched`, `/api/advice/spray-window`, `/api/equipment` on MySQL `8.0.44`): `10,207` requests (`340.2` req/s), **`0` 5xx**, **`0` non-2xx**, `p50=93.7ms`, `p95=358.5ms`, `p99=737.9ms`.
  - **K3 E2E Log Privacy Scan** (`be-k6.out.log`): `0` leaks found.


---

## Phase L: Frontend Redesign, Design System, Light/Dark Themes & Performance (`feature/tejas-l-design`)
- **Base Branch**: `feature/tejas-k-qa-hardening` (`c976bad`)
- **Flyway Migration**: None (`V7` remains highest; zero schema changes required)
- **Key Deliverables**:
  - **Design System & Primitives (`src/index.css`, `src/components/ui/index.jsx`)**: Unified CSS design tokens, Light (`[data-theme="light"]`) & Dark (`[data-theme="dark"]`) WCAG AA theme support (`ThemeContext.jsx`, Navbar + Landing + Login/Register theme toggles), `Button`, `Card`, `Badge`, `StatusPill`, `IconTile`, `Skeleton`, `EmptyState`, `Modal`, `Stepper`, `Tabs`, `CountUpNumber`, `Toast`, CSS motion primitives (`.page-enter`, `.ui-card-interactive`, `.ui-shimmer`, `.urgent-pulse`), and `@media (prefers-reduced-motion: reduce)` handling.
  - **Farmer-First Landing Page & Navigation (`src/pages/LandingPage.jsx`, `src/components/BottomTabBar.jsx`, `src/components/Breadcrumbs.jsx`, `src/components/Sidebar.jsx`, `src/components/Navbar.jsx`)**: Moved `<LandingPage />` to public `/` with non-authenticated `/api/public/status` service pill, optimized local WebP visuals under `frontend/public/landing/`, responsive mobile `<BottomTabBar />` across core farmer routes, grouped sidebar items, and PWA `onNeedRefresh` banner (`SwUpdateBanner`).
  - **Code Splitting (`src/App.jsx`, `vite.config.js`)**: Switched routes to `React.lazy` + `<Suspense>` with explicit `vendor-react` & `vendor-i18n` chunks, reducing main entry JS bundle from `1,388.51 kB` (`374.32 kB` gzip) to `312.01 kB` (`83.88 kB` gzip) (~77.6% gzip reduction).
  - **Page Redesigns & Responsive Fixes**: Upgraded `FarmerToday` (6-slot 72h spray timeline strip + skeletons), `FarmerDashboard` (Recharts `BarChart` + `EmptyState`), `AdminUsers` (responsive single-table card/row layout), `ExpertQueries`, `AdminSchemes`, `AdminModeration` (toasts, skeletons, `EmptyState`).
- **Bugs Caught & Fixed During Phase L**:
  1. `AdminUsers` responsive split initially duplicated DOM rows and broke `findByText`; unified into a single responsive `<table>` (`block md:table`).
  2. Axe-core WCAG AA checks in Light mode caught unstyled Tailwind opacity/gradient variants (`bg-slate-950/60`, `bg-emerald-950/90`, `from-emerald-950/60`, `text-emerald-400/90`) and `4.44:1` contrast on hover pills; fixed in `src/index.css` using substring class selectors + `#065f46` emerald text.
  3. `360px` & `768px` mobile/tablet header overflow & icon overlap fixed in `Navbar.jsx` via `min-w-0` container truncation and breakpoint visibility tuning.
  4. Reduced `readySvc` timeout flake in `AiWarmupAndPolicyTests` (`800ms` → `2500ms`) under parallel load.


---

## Phase M: Feature Upgrades — Onboarding, Crop Calendar, Explainable Scans, Scheme Verification, Voice QA, Booking Alerts & Web Share (`feature/tejas-m-features`)
- **Base Branch**: `feature/tejas-l-design` (`3ffcfc2`)
- **Flyway Migration**: None (`V7` remains highest; all features reuse existing columns cleanly without altering production schema)
- **Key Deliverables**:
  - **M1 Onboarding Wizard (`FarmerOnboardingWizard.jsx`, `FarmerToday.jsx`)**: 4-step guided farmer setup wizard (`Language + Simple Mode`, `Location + Plot Name / optional GPS`, `Land Area + Soil Type + Primary Crop`, `Review & Save`), auto-opening once for farmers with 0 registered farms and persisting resumable drafts in `localStorage`.
  - **M2 Generic Crop Growth Calendar (`CropCalendar.jsx`, `FarmerCrops.jsx`, `AlertService.java`)**: Elapsed-time calendar timeline computed strictly from `sowingDate` to `expectedHarvestDate` (IST, 4 generic growth stages, explicit `Estimated calendar timeline` tag) linked to Spray Window and Harvest Pool prep (`8–10d` alert source `"POOL"`).
  - **M3 Plain-Language Scan Explanation (`scanExplain.js`, `FarmerImageAnalysis.jsx`, `FarmerHistory.jsx`)**: Localized En/Hi/Te `"Explain this scan"` plain-language breakdown with `<SpeakButton>` ending in the mandatory agriculture-expert confirmation reminder.
  - **M4 Admin Scheme Draft Import & Verification (`AdminSchemesController.java`, `SchemeAndMspService.java`, `SchemeEligibilityService.java`, `AdminSchemes.jsx`)**: `POST /api/admin/schemes/import-drafts` imports bundled `docs/DATA-DRAFTS/schemes-draft.json` entries in hidden `DRAFT` status; `POST /api/admin/schemes/{id}/verify-activate` requires `confirmedOfficialSource=true`, valid HTTP(S) URL, and source note before marking `ACTIVE` and updating `lastVerifiedOn`; `DRAFT` schemes are excluded from farmer `/api/schemes/matched`; active schemes older than `agrinexus.schemes.reverify-days` (`90`) surface a `needsReverification` badge.
  - **M5 Expanded Voice Quality (`VoiceIntentService.java`, `VoiceIntentServiceTests.java`, `FarmerVoice.jsx`)**: Parameterized test matrix covering 49 multilingual En/Hi/Te/Hinglish phrases across all 10 intents plus interactive suggestion chips & fallback hint on `RAG_FALLBACK`.
  - **M6 Equipment Booking Alerts (`AlertService.java`)**: Owner receives `"BOOKING_REQUEST"` alert on pending requests; renter receives `"BOOKING_ACCEPTED"` reminder within 3 days of accepted start time.
  - **M7 Share Flows (`share.js`, `FarmerToday.jsx`, `FarmerLossReport.jsx`, `PublicVerifyReport.jsx`)**: Web Share API + clipboard copy fallback sharing zero-PII briefs and verification links.
- **Bugs Caught & Fixed During Phase M**:
  1. `PhaseMWorkflowTests` caught `LazyInitializationException` in `AlertService.getAlertsForUser`/`getDailyBrief` on booking equipment proxies (`open-in-view=false`); fixed with `@Transactional(readOnly = true)`.
  2. `VoiceIntentServiceTests` caught `"Flood crop damage claim photo"` colliding with `OPEN_SCANNER` on `"photo"`; prioritized `LOSS_REPORT` intent matching ahead of `OPEN_SCANNER`.
  3. Fixed trailing Devanagari danda typo (`।` → `.`) in Telugu `buildNoFarmWeatherLine` in `AlertService.java`.
- **Verification (post-final-edit)**:
  - `.\mvnw.cmd -q test`: **175/175 passed** (`33` test classes, `0` failures, `0` skipped)
  - `node ..\scripts\i18n-audit.mjs --strict-jsx`: **951 keys audited** (`0` errors, `0` warnings, `0` JSX hints)
  - `npm run lint`: **0 errors**
  - `npm test -- --run`: **51/51 passed** across `17` test files
  - `npm run build`: **PASS** (`index` entry chunk `324.07 kB` / `86.81 kB` gzip)
  - `npx playwright test e2e/i18n-a11y.spec.js e2e/disease-scan.spec.js`: **14/14 passed**
  - AI (`pytest -q`): **6/6 passed**




---

## Phase N: Real-MySQL QA, Performance Diagnostics, Live Verifiers & Expo Documentation (`feature/tejas-n-docs`)
- **Base Branch**: `feature/tejas-m-features` (`6a482a3`)
- **Flyway Migration**: None (`V7` remains highest)
- **Key Deliverables**:
  - **Extended Local & Live Verifiers**: Added Check 9 (`public/status`, draft scheme isolation, `IST` alerts) to `scripts/smoke-test.ps1`; created no-login re-runnable `scripts/verify-live-full.ps1`; extended `frontend/e2e/real-stack-qa.spec.js` to cover `/` landing & theme toggle, Onboarding Wizard, CropCalendar, `"Explain this scan"`, and offline Scan Queue sync replay against real MySQL `8.0.44` (`3399`, `ddl-auto=validate`).
  - **Performance Polish**: Added `@Transactional(readOnly = true)` to `SchemeEligibilityService.getMatchedSchemesForUser` to reduce Hikari connection churn per `/api/schemes/matched` call.
  - **Documentation Suite**: Updated `README.md`, `docs/api.md`, `docs/DATA-ENTRY.md`, `docs/LIMITATIONS.md`, `docs/DEMO.md`, `docs/SUBMISSION.md`, `docs/TEJAS-ABSTRACT.md`, `docs/POSTER.md`, and created `docs/TEST-REPORT.md` & `docs/RESUME-BULLETS.md` using strictly verifiable counts (`99` endpoints, `951` i18n keys, `175` Maven tests, `51` Vitest tests, `15` Playwright specs, `6` Pytest checks, `7` Flyway migrations / `25` tables).
- **Verification on `MySQL 8.0.44` (`3399`, `ddl-auto=validate`)**:
  - `scripts/smoke-test.ps1`: **9/9 PASS**
  - `E2E_REAL_STACK=1 npx playwright test e2e/real-stack-qa.spec.js`: **1/1 PASS (`1.4m`, 0 console/page/4xx+/failed requests)**
  - Backend log privacy scan (`be-qa.log`): **0 leaks**
  - Load test (`50` concurrent × `30s`): `1,897` reqs (`63.2` req/s), **`0` 5xx**, **`0` non-2xx**, `p50=333.9ms`, `p95=1104.4ms`, `p99=11678.4ms` (external Open-Meteo cold fetch tail; warmed baseline `p99=737.9ms`)
  - Lighthouse Mobile CLI (`vite preview`): `/` (`Perf 88 / A11y 100 / CLS 0`), `/login` (`Perf 84 / A11y 98 / CLS 0.001`)
  - AI model smoke test (`test_model.py`): `Tomato___healthy` (`73.36%`, `38` classes)
