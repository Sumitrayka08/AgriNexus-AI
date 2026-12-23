# AgriNexus AI — Honest Engineering Limitations & Disclaimers

AgriNexus AI is an educational & expo prototype engineered with production security practices, explicit safeguards, and transparent boundaries. Below are the verified limitations of each subsystem:

1. **Spray Window Heuristics (`GET /api/advice/spray-window`)**
   - Uses 72-hour Open-Meteo hourly weather variables (precipitation, precipitation probability, 6-hour washout lookahead, wind speed, temperature, humidity) with configurable thresholds (`agrinexus.spray.*`).
   - Provides **weather-based timing guidance only**. It **never prescribes chemical names, brands, or dosages** — always follow official pesticide labels and local agricultural officer instructions.
   - Falls back to a calm-morning baseline estimate when Open-Meteo is unreachable (`fallbackUsed=true`).

2. **Government Schemes & MSP (`schemes`, `msp_prices`)**
   - Ships with clearly labelled `SAMPLE - verify at the official portal` template schemes and an **empty `msp_prices` table** so no invented government rates or deadlines are ever presented as fact.
   - Profile eligibility matching is **indicative only**; always confirm eligibility, documents, and cutoff dates directly on official portals (`pmkisan.gov.in`, `pmfby.gov.in`, `cacp.dacnet.nic.in`, state agriculture portals).

3. **Crop Loss Evidence & Public Verification (`/farmer/loss-report`, `/verify/<reportId>`)**
   - Computes client WebCrypto SHA-256 + server SHA-256 verification before resizing (`<=1600px`) & EXIF-stripping images via `ImageIO`, seals an `Asia/Kolkata (IST)` finalized report hash, and embeds a verification QR via `zxing-core`.
   - **Explicit boundary**: Dossiers are **tamper-evident (SHA-256 digests + server timestamp), NOT tamper-proof** (camera-side staging or uncalibrated GPS accuracy cannot be prevented by software alone). Official loss intimation and claim decisions rest strictly with inspecting officers and official portals like PMFBY.

4. **Equipment Marketplace & Shared Harvest Pooling (`/farmer/equipment`)**
   - AgriNexus AI performs server-side cost estimation and double-booking protection (`@Lock(PESSIMISTIC_WRITE)`), reveals participant phone numbers **only after booking acceptance**, and supports admin moderation/bans.
   - **No payment processing**: Monetary settlement, fuel/operator agreements, and equipment safety occur off-platform directly between farmers; AgriNexus AI assumes no financial or operational liability.

5. **Plant Leaf Disease Classifier (`ai-services/`)**
   - Trained MobileNetV2 model covers 38 canonical PlantVillage crop-disease classes. Real-world field accuracy is not claimed without an externally validated in-field test set (`Admin -> Model Evaluation` shows measured farmer agreement rates honestly when feedback exists).

6. **Free-Tier Hosting, Localization Review & Database Verification**
   - Render free-tier web services sleep after inactivity; first cold requests may take ~45–90 seconds (`scripts/warm-up.ps1` wakes all services before demos).
   - Hindi and Telugu UI strings (`951` audited keys) were software-translated and pass strict structural & layout checks, and are flagged for final **native-speaker review** prior to formal expo publication. Diagnostic & loss PDFs render in English (`IST`) for font portability.
   - Local full-stack & Flyway `V1`–`V7` (`ddl-auto=validate`) verification ran on MySQL `8.0.44`; `dev.mysql.com` blocked automated `8.4` download (`403`), while production runs on Aiven MySQL `8.4`.
