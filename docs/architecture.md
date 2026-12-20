# AgriNexus AI - System Architecture Documentation

## 1. Overview
**AgriNexus AI** is a full-stack agricultural advisory and farm management platform built as a monorepo with three main runtime components: a React + Vite SPA (`frontend/`), a Spring Boot 4 REST API (`backend/`), and a Python FastAPI + PyTorch computer-vision microservice (`ai-services/`), backed by MySQL 8 (`database/`).

---

## 2. High-Level Architecture Diagram

```mermaid
flowchart LR
    UI["React 19 + Vite PWA (frontend/)"] -->|REST + Bearer JWT + Accept-Language| API["Spring Boot 4 API (backend/)"]
    API -->|JDBC / Flyway V1-V7 + Hibernate| DB[("MySQL 8.4 / Dev H2")]
    API -->|Multipart POST /predict?gradcam=| CV["FastAPI + MobileNetV2 + Grad-CAM (ai-services/)"]
    API -.->|Daily & 72h Hourly Forecast| METEO["Open-Meteo API"]
    API -.->|Optional Opt-in BHASHINI_ENABLED| BHASH["Bhashini ULCA / Dhruva"]
    API -.->|Optional LLM_API_KEY| LLM["External OpenAI-Compatible API"]
    QR["Public Verifier /verify/:id"] -->|Rate-limited SHA-256 Check| API
```

---

## 3. Technology Stack Breakdown

| Component | Path | Technology | Description |
| :--- | :--- | :--- | :--- |
| **Frontend** | [`frontend/`](../frontend) | React 19, Vite 8, React Router 7, Tailwind CSS 4, Recharts, react-i18next, Axios | Single Page Application offering Farmer, Expert, and Admin portals in EN/HI/TE with charts and heatmaps. |
| **Main Backend** | [`backend/`](../backend) | Java 17, Spring Boot 4.1.1, Spring Security, JJWT 0.12.6, Bucket4j 8.14, Caffeine, Flyway, OpenPDF 1.3.43, ZXing Core 3.5.3, Springdoc OpenAPI 3.2.1 | Stateless REST API handling JWT auth, RBAC, rate limiting, spray/weather timing, scheme matching, SHA-256 loss PDFs+QR, double-booking-safe equipment marketplace, and OpenAPI docs. |
| **Database** | [`database/`](../database) | MySQL 8.4 (`agrinexus_db`) + H2 `MODE=MySQL` dev fallback | Flyway-versioned schema (`V1`–`V7`) across users, farms, scans, alert dismissals, schemes, MSP, loss evidence photos, equipment bookings, moderation bans, and harvest pools. |
| **AI Computer Vision** | [`ai-services/`](../ai-services) | Python 3.10+, FastAPI, PyTorch, Torchvision MobileNetV2, Pillow, NumPy | Microservice performing CPU inference across 38 disease classes with Top-3 ranking, low-confidence flagging, and Grad-CAM thermal heatmaps. |
| **AI Assistant (RAG)** | `backend/src/main/java/com/agrinexus/service/` | Jaccard similarity search + `LlmService` | Searches MySQL `knowledge_chunks` and delegates to external LLM or built-in RAG fallback mode. |

---

## 4. Subsystems & Component Interactions

### 4.1. User System, Observability & Security Architecture
- **Stateless JWT Authentication**: `JwtAuthenticationFilter` parses `Authorization: Bearer <token>` and validates tokens signed with `JWT_SECRET` (enforced `>= 32` characters at startup via `@PostConstruct` in `JwtService`).
- **Farmer-Only Self-Registration & Admin Role Promotion**: `POST /api/auth/register` always creates a `FARMER` account and initializes a `FarmerProfile`, ignoring any requested `EXPERT`/`ADMIN`/unknown role. Elevated `EXPERT` or `ADMIN` roles are granted strictly by an administrator via `PUT /api/admin/users/{id}/role`, which also blocks self-demotion and removal of the last remaining administrator.
- **BCrypt Encryption**: All passwords are hashed with `BCryptPasswordEncoder` before storage.
- **Server-Side RBAC & Rate Limiting**: `SecurityConfig` restricts `/api/admin/**` and `/actuator/**` (other than `/actuator/health`) to `ROLE_ADMIN`, restricts `/api/expert/**` to `ROLE_EXPERT` / `ROLE_ADMIN` (while allowing `FARMER` to submit, list `/my`, and read their own query IDs), and emits JSON `401` / `403` payloads. `RateLimitingFilter` applies Bucket4j limits on auth and AI endpoints (`429` + `Retry-After`).
- **Correlation Logging**: `RequestCorrelationFilter` attaches/echoes `X-Request-Id` into SLF4J MDC for every HTTP request.

### 4.2. Computer Vision Subsystem (FastAPI + MobileNetV2 + Grad-CAM)
1. The farmer uploads a leaf image (`<= 5 MB`, `.jpg`/`.jpeg`/`.png`) to `POST /api/crop-image/analyze?gradcam=true`.
2. `CropImageAnalysisController` validates size, file extension, MIME content type, and JPEG/PNG magic bytes, then writes a server-generated UUID filename to `uploads/`.
3. `CropImageAnalysisService` posts `multipart/form-data` (`file`) to `${AI_SERVICE_URL}/predict?gradcam=true` inside a concurrency bulkhead (`Semaphore`, max 8 concurrent calls) with a ~90s cold-start retry window; failures throw a sanitized `AiServiceUnavailableException` (`503` + `Retry-After`). `POST /api/ai/warmup` (`AiWarmupService`) asynchronously wakes the AI service with a short timeout and returns `{"state":"ready"|"warming"}`.
4. FastAPI resizes the image to `224x224`, runs MobileNetV2 CPU inference (plus optional Grad-CAM over `features[-1]`), attaches remedies from `utils/remedies.py`, and returns top-1/top-3 predictions, `low_confidence`, and `heatmap_base64`.
5. Spring Boot persists the analysis in `crop_image_analysis`, applies `Accept-Language`/`?lang=` localization, and supports OpenPDF report export (`GET /api/crop-image/{id}/report`).

### 4.3. RAG AI Assistant Subsystem
1. Admins curate articles via `/api/admin/knowledge`; `KnowledgeBaseService` chunks text and stores entries in `knowledge_chunks`.
2. When a user sends a prompt to `POST /api/assistant/chat`, `RagVectorSearchService` retrieves the top 3 relevant chunks using Jaccard token similarity and keyword matching.
3. `LlmService` sends the prompt and RAG context to `LLM_API_URL` if `LLM_API_KEY` is configured, or falls back deterministically to the built-in RAG response formatter.
4. Conversations and messages are persisted in `assistant_conversations` and `assistant_messages`.

### 4.4. Weather-Aware Agronomy & Caching
- `WeatherService` queries Open-Meteo (`OpenMeteoClient`) with 7-day daily forecasts cached in Caffeine (`WEATHER_FORECAST_CACHE`, `WEATHER_GEOCODING_CACHE`) and degrades gracefully to a seasonal fallback if unreachable.
- Both `CropRecommendationService` (when `useLiveWeather=true`) and `IrrigationService` (`GET /api/irrigation/advice`) factor forecast temperature, humidity, and precipitation into their outputs with human-readable weather explanations.
