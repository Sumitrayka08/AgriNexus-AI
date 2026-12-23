# AgriNexus AI — Resume & Portfolio Bullets

> Every metric below traces directly to verified codebase artifacts or measured CI/local test outputs. Comment lines (`<!-- source: ... -->`) record the exact verification source.

1. Architected **AgriNexus AI**, a 3-tier agricultural advisory platform (React 19 + Vite PWA, Spring Boot 4 / Java 17 REST API, FastAPI + PyTorch MobileNetV2 microservice) backed by MySQL 8 across **7 additive Flyway migrations** (`V1`–`V7`, **25 database tables**).
   <!-- source: backend/src/main/resources/db/migration/V1__baseline_schema.sql .. V7__add_equipment_and_harvest_pools.sql -->

2. Secured **99 documented REST endpoints** with stateless JWT (`JWT_SECRET >= 32 chars` fail-fast validation), farmer-only self-registration, server-side RBAC (`FARMER`, `EXPERT`, `ADMIN`), Bucket4j IP rate limiting (`429` + `Retry-After`), MD5-free SHA-256 diagnostics, and parameterized endpoint security regression checks verifying `401`/`403` and cross-farmer IDOR protection across every user-owned resource.
   <!-- source: backend/src/test/java/com/agrinexus/EndpointInventoryAndSecurityTests.java (99 m.put entries verified against RequestMappingHandlerMapping) -->

3. Engineered an explainable leaf pathology pipeline classifying **38 PlantVillage crop-disease classes** across **14 crop groups** with optional softmax crop-filtering, Top-3 probability rankings, `<60%` low-confidence flags, **Grad-CAM visual heatmaps**, farmer feedback persistence, and **Asia/Kolkata (`IST`) OpenPDF + ZXing QR dossiers** (`0` invented accuracy claims).
   <!-- source: ai-services/model/class_names.json (38 classes, 14 crops) & backend/src/main/java/com/agrinexus/service/CropLossPdfService.java -->

4. Built a multilingual UI and keyword voice router supporting **3 languages (`English`, `Hindi`, `Telugu`)** across **951 audited i18n keys** (`0` missing keys, `0` hardcoded JSX warnings) with lazy-loaded Noto Devanagari/Telugu fonts, Web Speech API input/read-aloud, and a **49-phrase multilingual intent test matrix**.
   <!-- source: scripts/i18n-audit.mjs (951 keys) & backend/src/test/java/com/agrinexus/VoiceIntentServiceTests.java (49 @CsvSource cases) -->

5. Designed weather-aware agronomy workflows combining live **7-day & 72-hour Open-Meteo forecasts** with Caffeine caching (`WEATHER_FORECAST_CACHE`, `RECOMMENDATION_CACHE`) to power crop suitability scoring, irrigation guidance, `GREEN`/`YELLOW`/`RED` spray windows, and unified real-time farm alerts.
   <!-- source: backend/src/main/java/com/agrinexus/service/SprayWindowService.java, WeatherService.java, AlertService.java -->

6. Implemented tamper-evident geo-tagged crop-loss reporting with browser **WebCrypto SHA-256 hashing**, server-side EXIF-stripping (`<= 1600px`), QR verification (`/verify/{reportId}` withholding farmer PII), and a double-booking-safe (`LockModeType.PESSIMISTIC_WRITE`) equipment rental & `±3`-day harvest truck pooling system.
   <!-- source: backend/src/main/java/com/agrinexus/service/LossReportService.java & HarvestPoolService.java -->

7. Delivered code-split React 19 UI architecture (`React.lazy` + Workbox PWA offline scan/loss IndexedDB sync queues + Light/Dark WCAG AA themes), shrinking the main JS entry bundle by **77.6% gzip** (`374.32 kB` → **`86.81 kB`**) while achieving **0 serious/critical Axe-Core WCAG AA violations** across `360px`/`768px`/`1280px` viewports.
   <!-- source: frontend/vite.config.js build output & frontend/e2e/i18n-a11y.spec.js -->

8. Maintained automated multi-layer verification in **3 parallel GitHub Actions CI jobs** covering **175 Spring Boot JUnit/MockMvc tests** (`33` suites), **51 Vitest component tests** (`17` suites), **15 Playwright E2E specs** (including real MySQL full-stack journeys), and **6 FastAPI/Pytest checks**.
   <!-- source: .github/workflows/ci.yml, backend/target/surefire-reports/, frontend/vitest & playwright test runs, ai-services/pytest -->
