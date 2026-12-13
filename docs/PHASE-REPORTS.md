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
