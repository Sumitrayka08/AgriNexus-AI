# AgriNexus AI — 60–90 Second Live Walkthrough Script

**Target Duration:** ~75 seconds (max 90 seconds)  
**Pre-flight:** Run `powershell -ExecutionPolicy Bypass -File scripts\warmup.ps1` 2 minutes before recording so Render Backend and AI return `200` on the first click. Keep `demo.farmer@agrinexus.com` signed out on `/login` when recording starts (read password from your local backup outside Git; never type passwords visibly if recording unmasked).

| Time | Screen / Route | Exact Clicks on Screen | Voiceover (1 Line) |
| :--- | :--- | :--- | :--- |
| **0:00 – 0:10** | **Login (`/login`) → Dashboard** | Click email input → enter `demo.farmer@agrinexus.com` → paste password → click **Sign In** → land on `/farmer/dashboard`. | *"This is AgriNexus AI live on Vercel and Render—let's sign in to our Telangana farmer account."* |
| **0:10 – 0:25** | **Multilingual Switch & 7-Day Weather (`/farmer/dashboard`)** | Point at Karimnagar & Nizamabad summary cards + **7-Day Farm Weather Forecast** → click Topbar **English ▾** → select **हिन्दी**, pause 2s → select **తెలుగు**, pause 2s → switch back to **English**. | *"Farmers switch instantly between English, Hindi, and Telugu while checking live 7-day Open-Meteo weather forecasts for irrigation and spraying."* |
| **0:25 – 0:42** | **Apple Crop-Aware Scan (`/farmer/image-analysis`)** | Click **Disease Scanner** in sidebar → point to green **AI ready** badge → open **Which crop is this?** dropdown and select **Apple** → upload `frontend/e2e/fixtures/sample-leaf.png` → confirm **Generate Grad-CAM Attention Heatmap** is checked → click **Run Neural Analysis**. | *"In the Disease Scanner, selecting Apple narrows MobileNetV2 across 14 crops and 38 disease classes on our PyTorch AI service."* |
| **0:42 – 1:02** | **Top-3, Grad-CAM & Low-Confidence Guardrail** | Hover over side-by-side **Original Leaf** vs **Grad-CAM Attention** heatmap → point to **`Apple Apple scab` (~51.5%)**, **`Crop filter active`**, **Top-3 Differential Predictions** bars, and the amber **`Low Confidence Prediction` (<60%)** warning banner. | *"Because this synthetic sample scores around 51%, AgriNexus AI triggers its below-60% low-confidence warning alongside Top-3 probabilities and the Grad-CAM lesion heatmap—preventing overconfident wrong advice."* |
| **1:02 – 1:20** | **Scan History & IST PDF Report (`/farmer/history`)** | Click **Scan History** in sidebar → briefly hover over **Disease Frequency** chart → click **PDF Report** on the `Apple Apple scab` card → open downloaded PDF showing **Top-3** table and **`IST (Asia/Kolkata)`** timestamp. | *"Every scan logs cleanly to MySQL for trend tracking and exports a field-ready diagnostic PDF stamped in IST."* |

---

### Quick Recording Checklist
- Confirm browser zoom is **100%** at `1280×800` or `1440×900`.
- Highlight the **amber `<60%` Low Confidence banner** specifically during the Apple scan (~51.5%)—showing honest uncertainty rather than blindly trusting a single label is the core safety point.
- Keep `C:\Users\rayka\Desktop\AgriNexus-Backups\demo-account.txt` off-screen at all times.
