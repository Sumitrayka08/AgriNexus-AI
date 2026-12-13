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
