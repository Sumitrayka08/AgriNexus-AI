# AgriNexus-AI — Tejas Prototype Merge & Migration Safety Plan

## 1. Branch Stack (Additive, Non-Destructive History)

The Tejas upgrade branches are stacked linearly on top of `origin/main` (Phase 0 production baseline):

1. `feature/tejas-a-reliability` — AI warmup endpoint (`POST /api/ai/warmup`), cold-start bulkhead & retry policy, sanitized `503` + `Retry-After`, frontend `ErrorBoundary`, 404 route, Toast feedback, and 8-character password policy.
2. `feature/tejas-b-crop-scanner-eval` — Crop-aware AI scanning, numpy model evaluation endpoint, **Flyway migration `V4__add_scan_crop_and_feedback.sql`**, and scan accuracy feedback API/UI.
3. `feature/tejas-c-i18n-polish` — Full English / Hindi / Telugu localization, localized backend validation errors, lazy Indic fonts, `Intl` formatting, strict JSX/i18n parity audit.
4. `feature/tejas-d-voice` — Browser-only Web Speech voice input and read-aloud (`en-IN`, `hi-IN`, `te-IN`).
5. `feature/tejas-e-pwa-qr` — Installable PWA manifest/service worker, offline scan queue with auto-sync, client-side QR launcher, and dev Telangana seed data.
6. `feature/tejas-f-expo-packaging` — Warm-up script, automated Playwright showcase screenshots, and Tejas expo documentation (`docs/DEMO.md`, `docs/POSTER.md`, `docs/TEJAS-ABSTRACT.md`).
7. `feature/tejas-pdf-polish` — `FlywaySchemaValidationTests`, `docs/MERGE-PLAN.md`, and PDF report fixes (`Asia/Kolkata` timezone label, selected crop `"Not specified"` fallback, `"Uncertain result"` primary label when `lowConfidence=true`).

All branches preserve linear history (no rebase, no squash, no force-push, merge commits `--merge` only).

---

## 2. Production Database Migration Safety Review (`V1`–`V4`)

Production (`application-prod.properties`) runs:
- **MySQL 8.4** (Aiven Cloud)
- **Flyway enabled** (`spring.flyway.baseline-on-migrate=true`)
- **Hibernate `spring.jpa.hibernate.ddl-auto=validate`**

### New Migration in A–F: `backend/src/main/resources/db/migration/V4__add_scan_crop_and_feedback.sql`
- `ALTER TABLE crop_image_analysis ADD COLUMN selected_crop VARCHAR(100) NULL;`
- `CREATE TABLE IF NOT EXISTS scan_feedback (...)` with:
  - Signed `BIGINT AUTO_INCREMENT PRIMARY KEY`
  - `analysis_id BIGINT NOT NULL UNIQUE` referencing `crop_image_analysis(id)` (`BIGINT`, `ON DELETE CASCADE`)
  - `user_id BIGINT NOT NULL` referencing `users(id)` (`BIGINT`, `ON DELETE CASCADE`)
  - `is_correct BOOLEAN NOT NULL`, `actual_disease VARCHAR(255) NULL`, `created_at DATETIME`, `updated_at DATETIME`
  - Index `idx_scan_feedback_user` and explicit foreign-key constraint names `fk_scan_feedback_analysis` and `fk_scan_feedback_user`.

### Safety Checks Performed
- **MySQL 8.0 / 8.4 syntax compliance:** No unsupported `ADD COLUMN IF NOT EXISTS` or `CREATE INDEX IF NOT EXISTS` syntax. Table/column definitions inherit database defaults (InnoDB / `utf8mb4`) consistently with `V1__baseline_schema.sql`.
- **Foreign-key compatibility:** Both `analysis_id` and `user_id` match the exact column type (`BIGINT`) and signedness (signed) of `crop_image_analysis.id` and `users.id`.
- **Zero destructive changes:** Strictly additive (nullable column + new table); no column drops, renames, or data rewrites.
- **Automated entity validation:** `backend/src/test/java/com/agrinexus/FlywaySchemaValidationTests.java` boots the Spring context on H2 (`MODE=MySQL`) with Flyway `V1`–`V4` enabled and `spring.jpa.hibernate.ddl-auto=validate`, asserting all 14 tables and all `V2`/`V3`/`V4` columns match JPA entities (`CropImageAnalysis`, `ScanFeedback`, `Farm`, etc.).
- **Local MySQL runtime check:** **NOT DONE** — `MySQL80` is present locally, but `backend/.env.local` has no local MySQL root password (`DB_PASSWORD` empty), so `mysql.exe` could not authenticate to run a throwaway schema check.

---

## 3. Critical Production Rollback Warning (Read Before Merging!)

> **IMPORTANT — Back Up Aiven MySQL BEFORE Merging to `main`**
>
> Once `V4__add_scan_crop_and_feedback.sql` executes on Aiven MySQL:
> - Flyway records schema version `4` in `flyway_schema_history`.
> - The older Phase 0 backend currently on `main` runs with **Flyway + `ddl-auto=validate`** and only knows migrations `V1`–`V3`.
> - If you revert only the Git code or redeploy the old Phase 0 container against the migrated Aiven database, **the Phase 0 backend will fail to start** because Flyway/validation encounters an unknown applied migration (`V4`) and schema state.
>
> **Therefore, rollback after `V4` runs requires restoring your Aiven MySQL backup/export taken before the merge—not just reverting code.**

---

## 4. Merge Sequence Checklist

1. **Take manual Aiven MySQL export/backup** before opening/merging the PR into `main`.
2. Open PR from `feature/tejas-pdf-polish` into `main` (which cleanly carries Phases A–F + migration validation + PDF polish).
3. Wait for all GitHub Actions CI jobs (`backend`, `frontend`, `ai-services`) to finish green.
4. Merge using a **standard merge commit (`--merge`)**. Do **not** squash, do **not** use `--admin`, and do **not** delete the feature branches.
5. Wait for Render backend, Render AI service, and Vercel frontend deployments to turn live, then run live end-to-end verification (`scripts/verify-live.ps1` plus Tejas endpoints).
