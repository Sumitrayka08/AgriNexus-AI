# AgriNexus AI - System Architecture Documentation

## 1. Overview
**AgriNexus AI** is an intelligent full-stack agricultural assistance and farm management platform. The platform empowers farmers with AI-driven crop recommendations, computer vision image analysis for crop disease detection, real-time consultation with agricultural experts, and an interactive RAG-based AI assistant.

The application follows a distributed, multi-service architecture designed for scalability, modularity, and strong security.

---

## 2. High-Level Architecture Diagram

```
+-----------------------------------------------------------------------+
|                            React Frontend                             |
|                    (Vite, React Router, Tailwind CSS)                 |
+-----------------------------------------------------------------------+
                                   |
                         HTTP / REST APIs (JWT)
                                   v
+-----------------------------------------------------------------------+
|                          Spring Boot Backend                          |
|         (Java 17, Spring Security, JWT, Spring Data JPA, RAG)          |
+-----------------------------------------------------------------------+
         |                                           |
    JDBC / JPA                                 HTTP / Multipart
         v                                           v
+------------------+                       +-------------------+
|  MySQL Database  |                       |  FastAPI AI Svc   |
|  (agrinexus_db)  |                       | (PyTorch Mobile-  |
+------------------+                       |     NetV2)        |
                                           +-------------------+
```

---

## 3. Technology Stack Breakdown

| Component | Technology | Description |
| :--- | :--- | :--- |
| **Frontend** | React 18, Vite, JavaScript, Axios, Lucide React, Tailwind CSS | Single Page Application (SPA) offering dedicated portals for Farmers, Experts, and Admins. |
| **Main Backend** | Spring Boot 3.x, Java 17, Spring Security, JWT, Spring Data JPA, Hibernate | Secure REST API server handling user authentication, core domain logic, role-based authorization, and RAG search. |
| **Database** | MySQL 8.x | Relational storage for user profiles, farm records, crops, soil/irrigation metrics, disease analysis logs, query tickets, and knowledge bases. |
| **AI Computer Vision** | Python 3.10+, FastAPI, PyTorch, Torchvision, MobileNetV2, Pillow | Microservice executing deep learning image classification for crop leaf disease detection. |
| **AI Assistant (RAG)** | Custom Agronomic RAG Vector Engine + External LLM Integration | Retrieval-Augmented Generation system using TF-IDF & Jaccard similarity search over structured agricultural knowledge documents. |

---

## 4. Subsystems & Component Interactions

### 4.1. User System & Security Architecture
- **Stateless JWT Authentication**: Spring Security handles requests using a custom `JwtAuthenticationFilter`.
- **BCrypt Encryption**: All user passwords are encrypted using BCrypt before persisting to MySQL.
- **Role-Based Access Control (RBAC)**: Enforces granular role permissions across three user roles:
  - `ROLE_FARMER`: Access to personal farm records, crop recommendations, image analysis, expert queries, and AI assistant.
  - `ROLE_EXPERT`: Access to assigned/open farmer query tickets, expert dashboard, and resolution workflow.
  - `ROLE_ADMIN`: Full system administration, user management, knowledge base curation, and analytics.

### 4.2. Computer Vision Subsystem (FastAPI + MobileNetV2)
1. **Request Flow**:
   - The farmer uploads a crop leaf image on the React UI.
   - React sends a `multipart/form-data` request to `/api/crop-image/analyze` on Spring Boot with the JWT header.
   - Spring Boot forwards the raw byte array stream to the FastAPI endpoint `POST http://localhost:8000/predict`.
   - FastAPI preprocesses the image using PyTorch transforms (Resize 224x224, Normalize via ImageNet stats).
   - MobileNetV2 performs CPU-based inference and returns the predicted disease label and confidence percentage.
   - Spring Boot injects specific treatment/remedy guidance, saves the analysis log into `crop_image_analyses` table, and returns the result to the React UI.

### 4.3. RAG AI Assistant Subsystem
1. **Document Ingestion**:
   - Admins add domain knowledge documents via `/api/admin/knowledge`.
   - `KnowledgeBaseService` splits documents into semantic chunks and updates the vector search index (`KnowledgeChunk`).
2. **Retrieval & Augmentation**:
   - When a user asks a question via `/api/assistant/chat`, `RagVectorSearchService` computes word overlap and term frequency similarity across knowledge chunks.
   - Top relevant contexts are extracted and combined into an augmented prompt.
   - `LlmService` passes the context to the active LLM provider (or falls back to built-in domain agronomic synthesis if external API key is unconfigured).
   - The final answer is saved in `assistant_messages` for conversation history.

---

## 5. Security Principles
- **No Hardcoded Credentials**: Database passwords, JWT secrets, and API keys are provided via environment variables.
- **Data Isolation**: Farmers can only read/write their own farms, soil reports, recommendations, and query tickets.
- **Server-Side Authorization Validation**: Role verification is strictly enforced at backend endpoints using `@PreAuthorize` / `SecurityFilterChain` rules.

