# AgriNexus AI — TEJAS Engineering Expo Abstract

- **Project Title**: AgriNexus AI — Multilingual Intelligent Farm Advisory & Plant Pathology Platform
- **Live Services**: Frontend (`https://agrinexus-ai-frontend.vercel.app`), Backend (`https://backend-2-w4b0.onrender.com`), AI Service (`https://agrinexus-ai-service-rf6v.onrender.com`)
- **Institution**: Anurag University — TEJAS Engineering Expo (`[TO FILL: Department & Year]`, `[TO FILL: Stall Number]`)
- **Team Name**: `[TO FILL: Team Name]`
- **Team Members**: `[TO FILL: Names & Roll Numbers]`
- **Faculty Guide**: `[TO FILL: Guide Name & Department]`

## Abstract (~250 words)

Smallholder farmers often face delayed access to agronomic guidance, language barriers in technical tools, and unreliable mobile connectivity at the field edge. **AgriNexus AI** is a full-stack agricultural decision-support platform designed to deliver explainable leaf disease diagnosis, weather-aware crop and irrigation guidance, and multilingual farm management in **English, Hindi, and Telugu**.

The platform integrates three decoupled services: a **React 19 + Vite** progressive web application (PWA), a **Spring Boot 4 (Java 17)** REST API with stateless JWT authentication, role-based access control (`FARMER`, `EXPERT`, `ADMIN`), Bucket4j rate limiting, OpenPDF report export, and **Flyway (`V1`–`V4`) MySQL** persistence, and a **FastAPI + PyTorch MobileNetV2** computer-vision microservice (`8.9 MB` model trained on `38` PlantVillage classes across `14` crops).

To bridge the gap between controlled laboratory datasets and real farm fields, AgriNexus AI lets farmers optionally select the target crop (`GET /crops`) to restrict and renormalize softmax classification, inspects model focus using **Grad-CAM heatmaps**, flags predictions below `60%` confidence, and records real farmer **Yes/No feedback** (`scan_feedback`) alongside an optional offline evaluation harness (`evaluate.py`) for honest field accuracy measurement (real-world field accuracy is currently **unverified** because no `eval_data/` field image set exists in the repository).

AgriNexus AI integrates **7-day Open-Meteo weather forecasts** into both crop recommendation rules and daily irrigation advice, includes a **TF-IDF/Jaccard RAG Farm Assistant**, and supports browser-side **Web Speech (`en-IN`, `hi-IN`, `te-IN`)** voice input/read-aloud plus **IndexedDB** offline scan queueing *(supported, verified by automated tests across `77` Spring Boot tests, `36` Vitest unit tests, `10` Playwright + Axe-Core E2E specs, `6` Pytest AI checks, and `574` audited i18n keys)*.

## Keywords
Precision Agriculture, Plant Disease Classification, MobileNetV2, Grad-CAM Explainability, Spring Boot, Progressive Web App, Telugu & Hindi Localization
