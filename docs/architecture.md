# AgriNexus AI - System Architecture Documentation

## 1. Overview
**AgriNexus AI** is a full-stack agricultural advisory and farm management platform built as a monorepo with three main runtime components: a React + Vite SPA (`frontend/`), a Spring Boot 4 REST API (`backend/`), and a Python FastAPI + PyTorch computer-vision microservice (`ai-services/`), backed by MySQL 8 (`database/`).

---

## 2. High-Level Architecture Diagram

```mermaid
flowchart LR
    UI["React 19 + Vite SPA (frontend/)"] -->|REST + Bearer JWT| API["Spring Boot 4 API (backend/)"]
    API -->|JDBC / Hibernate JPA| DB[("MySQL 8 (agrinexus_db)")]
    API -->|Multipart POST /predict| CV["FastAPI + MobileNetV2 (ai-services/)"]
    API -.->|Optional LLM_API_KEY| LLM["External OpenAI-Compatible API"]
```

---

## 3. Technology Stack Breakdown

| Component | Path | Technology | Description |
| :--- | :--- | :--- | :--- |
| **Frontend** | [`frontend/`](../frontend) | React 19, Vite 8, React Router 7, Tailwind CSS 4, Axios | Single Page Application offering Farmer, Expert, and Admin portals. |
| **Main Backend** | [`backend/`](../backend) | Java 17, Spring Boot 4.1.1, Spring Security, JJWT 0.12.6, Springdoc OpenAPI 3.2.1 | Stateless REST API handling JWT authentication, RBAC, domain CRUD, RAG assistant, and OpenAPI docs. |
| **Database** | [`database/`](../database) | MySQL 8.0 (`agrinexus_db`) | Relational storage for users, profiles, farms, crops, soil/irrigation logs, image analyses, queries, and RAG chunks. |
| **AI Computer Vision** | [`ai-services/`](../ai-services) | Python 3.11, FastAPI, PyTorch, Torchvision MobileNetV2, Pillow | Microservice performing CPU inference across 38 plant leaf disease classes. |
| **AI Assistant (RAG)** | `backend/src/main/java/com/agrinexus/service/` | Jaccard similarity search + `LlmService` | Searches MySQL `knowledge_chunks` and delegates to external LLM or built-in RAG fallback mode. |

---

## 4. Subsystems & Component Interactions

### 4.1. User System & Security Architecture
- **Stateless JWT Authentication**: `JwtAuthenticationFilter` parses `Authorization: Bearer <token>` and validates tokens signed with `JWT_SECRET` (enforced `>= 32` characters at startup via `@PostConstruct` in `JwtService`).
- **BCrypt Encryption**: All passwords are hashed with `BCryptPasswordEncoder` before storage.
- **Server-Side RBAC**: `SecurityConfig` restricts `/api/admin/**` to `ROLE_ADMIN`, restricts `/api/expert/**` to `ROLE_EXPERT` / `ROLE_ADMIN` (while allowing `FARMER` to submit, list `/my`, and read their own query IDs via `ExpertQueryService`), and emits JSON `401` / `403` payloads via custom handlers.

### 4.2. Computer Vision Subsystem (FastAPI + MobileNetV2)
1. The farmer uploads a leaf image (`<= 5 MB`, `.jpg`/`.jpeg`/`.png`) to `POST /api/crop-image/analyze`.
2. `CropImageAnalysisController` validates size, file extension, MIME content type, and JPEG/PNG magic bytes, then writes a server-generated UUID filename to `uploads/`.
3. `CropImageAnalysisService` posts `multipart/form-data` (`file`) to `${AI_SERVICE_URL}/predict` with up to 3 retry attempts.
4. FastAPI resizes the image to `224x224`, runs MobileNetV2 CPU inference, attaches a remedy from `utils/remedies.py`, and returns `{ disease, confidence, recommendation }`.
5. Spring Boot persists the record in `crop_image_analysis` and returns the result to the frontend.

### 4.3. RAG AI Assistant Subsystem
1. Admins curate articles via `/api/admin/knowledge`; `KnowledgeBaseService` chunks text and stores entries in `knowledge_chunks`.
2. When a user sends a prompt to `POST /api/assistant/chat`, `RagVectorSearchService` retrieves the top 3 relevant chunks using Jaccard token similarity and keyword matching.
3. `LlmService` sends the prompt and RAG context to `LLM_API_URL` if `LLM_API_KEY` is configured, or falls back deterministically to the built-in RAG response formatter.
4. Conversations and messages are persisted in `assistant_conversations` and `assistant_messages`.
