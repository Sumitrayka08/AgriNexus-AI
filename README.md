# AgriNexus AI 🌾🤖

> **Tagline:** Intelligent Agriculture Assistance & Farm Management Platform

AgriNexus AI is a state-of-the-art, full-stack digital agriculture platform built to empower farmers, agricultural experts, and farm managers. The system combines modern web technologies with machine learning, computer vision, and Retrieval-Augmented Generation (RAG) to provide real-time farming assistance, crop disease diagnostics, soil/irrigation tracking, and expert query management.

---

## 🌟 Key Features

### 🚜 Farmer Portal
- **Dashboard & Farm Management**: Register and manage multiple farm lands with location, acreage, soil classification, and irrigation sources.
- **Crop Lifecycle Tracking**: Record planted crops, growth status, variety, planting date, and expected harvest timelines.
- **Soil & Irrigation Logs**: Detailed recording of soil test metrics (pH, N, P, K, moisture, organic content) and watering schedules.
- **AI Crop Recommendation**: Intelligent, data-driven crop suggestions based on soil metrics, temperature, humidity, rainfall, and season.
- **AI Crop Leaf Disease Diagnosis**: Upload crop leaf photographs to get instant plant disease identification powered by PyTorch MobileNetV2 along with tailored chemical and organic treatment plans.
- **Expert Q&A Tickets**: Submit query tickets directly to certified agricultural experts with real-time status tracking.
- **AI Farming Assistant (RAG)**: Chat with an agronomic AI assistant that retrieves relevant knowledge base articles to deliver precise farming advice.

### 🔬 Agriculture Expert Portal
- **Expert Dashboard**: Real-time stats on pending, in-progress, and resolved farmer query tickets.
- **Ticket Resolution Portal**: Review farmer questions, examine context, and submit structured expert responses.

### 🛡️ Administrator Portal
- **System Dashboard**: Complete platform oversight with user statistics, query metrics, disease diagnosis logs, and system analytics.
- **User Management**: View, filter, and assign/update user roles (`FARMER`, `EXPERT`, `ADMIN`).
- **RAG Knowledge Base Curation**: Add, update, and index agricultural articles and documentation into the AI vector knowledge base.

---

## 🏗️ Technology Architecture

- **Frontend**: React 18, Vite, JavaScript, Tailwind CSS, Axios, Lucide React Icons, React Router 6.
- **Backend**: Java 17, Spring Boot 3.x, Spring Security (JWT), Spring Data JPA, Hibernate, Maven.
- **Database**: MySQL 8.x (`agrinexus_db`).
- **AI Computer Vision**: Python 3.10+, FastAPI, PyTorch, Torchvision MobileNetV2 (38 plant disease classes), Pillow.
- **AI Assistant (RAG)**: Jaccard vector search over MySQL `knowledge_chunks` with optional external LLM synthesis (`LLM_API_KEY`, `LLM_API_URL`, `LLM_MODEL`). When `LLM_API_KEY` is blank or unset, it runs in **fallback RAG mode**, returning retrieved knowledge-base context and agronomic guidance directly without an external API key.

---

## 📁 Repository Structure

```
AgriNexus-AI/
├── frontend/                     # React + Vite Single Page Application
├── backend/                      # Spring Boot Java REST API Server
├── ai-services/                  # FastAPI + PyTorch MobileNetV2 Inference Service
├── database/                     # MySQL Schema DDL scripts
├── docs/                         # Detailed Documentation
│   ├── architecture.md
│   ├── database.md
│   ├── api.md
│   ├── ai.md
│   └── development.md
├── render.yaml                   # Unified Render Blueprint (backend + AI service)
├── .env.example                  # Root environment variable template
└── README.md                     # Root Project README
```

---

## 🚀 Quick Start Guide

### 1. Database Setup
Create a MySQL database named `agrinexus_db`:
```sql
CREATE DATABASE agrinexus_db;
```

### 2. Launch FastAPI AI Service
```bash
cd ai-services
python -m venv venv
# Activate venv (Windows: .\venv\Scripts\activate, Linux/Mac: source venv/bin/activate)
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8000 --reload
```

### 3. Launch Spring Boot Backend
```bash
cd backend
mvn spring-boot:run
```
*Backend runs on `http://localhost:8080`*

### 4. Launch React Frontend
```bash
cd frontend
npm install
npm run dev
```
*Frontend runs on `http://localhost:5173`*

---

## 🔑 Seeded User Accounts (Environment-Driven)

`DataInitializer` optionally seeds initial accounts only when they do not already exist and the corresponding password environment variable is provided (passwords are never reset on startup or hardcoded):

| Role | Email | Password Environment Variable |
| :--- | :--- | :--- |
| **Admin** | `admin@agrinexus.com` | `ADMIN_PASSWORD` |
| **Expert** | `expert@agrinexus.com` | `EXPERT_PASSWORD` |
| **Farmer** | `farmer@agrinexus.com` | `FARMER_PASSWORD` |

If any variable is unset, `DataInitializer` skips creating that account and logs a warning.

---

## 📚 Further Documentation

For in-depth details, refer to the documents in the `docs/` folder:
- [System Architecture](docs/architecture.md)
- [Database Schema & ERD](docs/database.md)
- [REST API Endpoints](docs/api.md)
- [AI & ML Systems](docs/ai.md)
- [Development Guide](docs/development.md)

---

## 📄 License
This project is released under the MIT License.

