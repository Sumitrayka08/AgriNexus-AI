# AgriNexus AI — Live Expo Booth Demo Script (TEJAS)

Designed for non-technical visitors, farmers, school students, and faculty judges in **~30–60 seconds per visitor**.

---

## Before Visitors Arrive (Morning Setup)

1. Warm up free-tier Render instances 5 minutes before the booth opens:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\warm-up.ps1 `
     -BackendUrl https://backend-2-w4b0.onrender.com `
     -AiUrl https://agrinexus-ai-service-rf6v.onrender.com `
     -FrontendUrl https://agrinexus-ai-frontend.vercel.app
   ```
   *(Or for local expo backup with zero Wi-Fi dependence: `powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1`.)*
2. Log into a demo **Farmer** tab (`farmer@agrinexus.com` in local `dev`) and keep a printed/on-screen QR code ready via **Open on phone** in the top bar.
3. Place 2–3 sample leaf photos on the desktop/phone (e.g., tomato leaf spot, healthy leaf).

---

## 30-Second Visitor Flow

1. **Phone, Landing Page & Language Hook (5s)**
   - Start from the public **Landing Page** (`/`) showing the live AI/API readiness indicator and toggle **Light / Dark** sun-safe contrast mode.
   - Point at the Navbar **Open on phone** QR button (or printed poster QR). Let visitors scan and install the PWA.
   - Switch the Navbar language dropdown live: **English → हिन्दी → తెలుగు**. Notice every heading, crop badge, number, and Telugu typography updates immediately.

2. **Quick Setup, Telangana Farm Context & Crop Growth Calendar (5s)**
   - Mention the 4-step **Setup Wizard** for first-time farmers, then open **My Crops** (`/farmer/crops`) to show the estimated **Crop Growth Calendar** timeline (`Sowing` → `Vegetative` → `Flowering` → `Harvest Ready`), and open **Farmer Dashboard** for **Live Weather Forecast**.

3. **Crop-Aware Leaf Disease Scan, Grad-CAM & Plain-Language Explainer (15s)**
   - Open **Disease Scanner** → point out the green **AI ready** status chip.
   - Select **Which crop is this? → Tomato** (narrowing `38` classes to tomato classes).
   - Upload a leaf photo → click **Run Neural Analysis**.
   - Show the **primary disease**, **Top-3 probability bars**, side-by-side **Grad-CAM Attention Heatmap**, and click **Explain this scan** + **Read aloud** so visitors hear a plain-language localized explanation ending with the agriculture-expert confirmation reminder (`Web Speech API` in Chrome/Edge; zero audio uploaded).
   - Point out **Was this diagnosis correct? Yes / No** and explain that real farmer feedback feeds the honest **Model Evaluation** dashboard (`/admin/evaluation`) instead of fake accuracy numbers.

4. **Voice-First Today Hub, 72h Spray Window & Community Features (Phases G–I — 20s)**
   - Open **Today Home** (`/farmer/today`): click **Play today's brief** and toggle **Simple Mode** for large cards + long-press audio readout.
   - Ask **Voice Assistant** (`/farmer/voice`): *"If it rains tomorrow, when should I spray?"* -> jumps directly into the 72h `GREEN`/`YELLOW`/`RED` spray timeline.
   - Show **Schemes & MSP** (`/farmer/schemes` with clearly marked `SAMPLE` tags and official portal links), **Loss Evidence & PDF** (`/farmer/loss-report` -> QR -> `/verify/<id>`), and **Equipment & Harvest Pool** (`/farmer/equipment` proportional truck cost split).

5. **Fallback if Expo Hall Wi-Fi Drops**
   - Toggle airplane mode or explain offline resilience: cached dashboard/farms stay readable, new leaf scans save directly into the browser **IndexedDB Offline Scan Queue**, and automatically upload the moment signal returns.

5. **30-Second Wrap-Up Question for Judges**
   - Switch to **AI Farm Bot (RAG)** or **Download Diagnosis PDF** (noting PDFs render in English for universal font compatibility while full Hindi/Telugu stay on screen and voice).
