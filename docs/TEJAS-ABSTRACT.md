# AgriNexus AI — TEJAS Engineering Expo Abstract

- **Project Title**: AgriNexus AI — Multilingual Intelligent Farm Advisory & Plant Pathology Platform
- **Live Services**: Frontend (`https://agrinexus-ai-frontend.vercel.app`), Backend (`https://backend-2-w4b0.onrender.com`), AI Service (`https://agrinexus-ai-service-rf6v.onrender.com`)
- **Institution**: Anurag University — TEJAS Engineering Expo (`[TO FILL: Department & Year]`, `[TO FILL: Stall Number]`)
- **Team Name**: `[TO FILL: Team Name]`
- **Team Members**: `[TO FILL: Names & Roll Numbers]`
- **Faculty Guide**: `[TO FILL: Guide Name & Department]`

## Abstract (~250 words)

Smallholder farmers often face delayed access to agronomic guidance, language barriers in technical tools, and unreliable mobile connectivity at the field edge. **AgriNexus AI** is a full-stack agricultural decision-support platform designed to deliver explainable leaf disease diagnosis, weather-aware crop and irrigation guidance, and multilingual farm management in **English, Hindi, and Telugu**.

The platform integrates three decoupled services: a **React 19 + Vite** progressive web application (PWA) with Light/Dark themes and code-split routes (`86.81 kB` gzip entry), a **Spring Boot 4 (Java 17)** REST API (`99` endpoints) with stateless JWT authentication, role-based access control (`FARMER`, `EXPERT`, `ADMIN`), Bucket4j rate limiting, OpenPDF + ZXing QR reports, and **Flyway (`V1`–`V7`, 25 tables) MySQL** persistence, and a **FastAPI + PyTorch MobileNetV2** computer-vision microservice (`8.9 MB` model trained on `38` PlantVillage classes across `14` crops).

To bridge the gap between controlled laboratory datasets and real farm fields, AgriNexus AI lets farmers optionally select the target crop (`GET /crops`) to restrict and renormalize softmax classification, inspects model focus using **Grad-CAM heatmaps**, flags predictions below `60%` confidence, generates plain-language `"Explain this scan"` voice summaries, and records real farmer **Yes/No feedback** (`scan_feedback`) alongside an optional offline evaluation harness (`evaluate.py`) for honest field accuracy measurement (real-world field accuracy is currently **unverified** because no `eval_data/` field image set exists in the repository).

AgriNexus AI integrates **7-day & 72-hour Open-Meteo weather forecasts** into crop recommendations, irrigation advice, and `GREEN`/`YELLOW`/`RED` spray windows, provides a deterministic **49-phrase En/Hi/Te Voice Intent Router**, Crop Growth Calendar, Official Scheme Draft Verification (`DRAFT`→`ACTIVE`), SHA-256 geo-tagged Loss Reports (`/verify/{id}`), Equipment & Harvest Pool matching, and **IndexedDB** offline scan & loss queues *(verified across `175` Spring Boot tests, `51` Vitest tests, `15` Playwright specs including real MySQL E2E + Axe WCAG AA, `6` Pytest AI checks, and `951` audited i18n keys)*.

## Keywords
Precision Agriculture, Plant Disease Classification, MobileNetV2, Grad-CAM Explainability, Spring Boot, Progressive Web App, Telugu & Hindi Localization
