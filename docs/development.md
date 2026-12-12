# AgriNexus AI - Development & Setup Guide

## 1. Prerequisites
Before setting up AgriNexus AI, ensure the following software is installed on your system:

- **Java Development Kit (JDK)**: Java 17 or higher
- **Node.js**: v18.x or higher (with npm)
- **Python**: v3.10 or higher (with pip)
- **Database**: MySQL Server 8.0+
- **Build Tool**: Apache Maven 3.8+ (or Maven Wrapper included)

---

## 2. Database Setup

1. Open MySQL Command Line or Workbench and create the database:
   ```sql
   CREATE DATABASE agrinexus_db;
   ```
2. Create or verify your MySQL user account (default development credentials in `application.properties`: user: `root`, password: `password`).
3. Alternatively, set environment variables:
   - `DB_HOST=localhost`
   - `DB_PORT=3306`
   - `DB_NAME=agrinexus_db`
   - `DB_USER=root`
   - `DB_PASS=password`

---

## 3. Backend Setup (Spring Boot)

1. Navigate to the Spring Boot backend directory:
   ```bash
   cd backend
   ```
2. Build the project using Maven:
   ```bash
   mvn clean package -DskipTests
   ```
3. Run the unit & integration tests:
   ```bash
   mvn test
   ```
4. Start the Spring Boot backend application:
   ```bash
   mvn spring-boot:run
   ```
5. Backend will start listening at: `http://localhost:8080`

---

## 4. AI Service Setup (FastAPI & PyTorch)

1. Navigate to the AI service directory:
   ```bash
   cd ai-services
   ```
2. Create and activate a Python virtual environment:
   ```bash
   # Windows
   python -m venv venv
   .\venv\Scripts\activate

   # Linux/macOS
   python3 -m venv venv
   source venv/bin/activate
   ```
3. Install required Python packages:
   ```bash
   pip install -r requirements.txt
   ```
4. Start the FastAPI server using Uvicorn:
   ```bash
   uvicorn app:app --host 0.0.0.0 --port 8000 --reload
   ```
5. AI Service health check endpoint will be available at `http://localhost:8000/health`.

---

## 5. Frontend Setup (React & Vite)

1. Navigate to the frontend directory:
   ```bash
   cd frontend
   ```
2. Install npm dependencies:
   ```bash
   npm install
   ```
3. Start the Vite development server:
   ```bash
   npm run dev
   ```
4. Open your browser and navigate to: `http://localhost:5173`

---

## 6. Default Demo User Accounts
The system automatically seeds demo accounts upon initial backend startup via `DataInitializer`:

| Role | Email | Default Password |
| :--- | :--- | :--- |
| **Administrator** | `admin@agrinexus.com` | `REDACTED` |
| **Agriculture Expert** | `expert@agrinexus.com` | `REDACTED` |
| **Farmer** | `farmer@agrinexus.com` | `REDACTED` |

---

## 7. Verification & Testing

### Running Frontend Production Build Test
```bash
cd frontend
npm run build
```

### Running Backend Unit & Integration Tests
```bash
cd backend
mvn test
```

