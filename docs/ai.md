# AgriNexus AI - AI & Machine Learning Documentation

## 1. Overview
AgriNexus AI incorporates two distinct AI sub-systems:
1. **Computer Vision Subsystem**: MobileNetV2 PyTorch deep learning model hosted on FastAPI for instant crop leaf disease identification.
2. **RAG AI Assistant Subsystem**: Retrieval-Augmented Generation engine backed by agronomic knowledge indexing, TF-IDF / vector search, and LLM text generation.

---

## 2. Crop Disease Classification (MobileNetV2)

### 2.1. Model Architecture
- **Base Model**: `MobileNetV2` fine-tuned for Plant Pathology across 38 distinct plant and disease categories (e.g., Apple Scab, Tomato Early Blight, Corn Common Rust, Potato Late Blight, Healthy leaves).
- **Framework**: PyTorch & Torchvision.
- **Inference Service**: Python FastAPI running on CPU/GPU.
- **Model File**: Pre-loaded once at FastAPI startup (`ai-services/model/mobilenetv2_plant.pth`).

### 2.2. Image Preprocessing Pipeline
```python
transforms.Compose([
    transforms.Resize((224, 224)),
    transforms.ToTensor(),
    transforms.Normalize(
        mean=[0.485, 0.456, 0.406],
        std=[0.229, 0.224, 0.225]
    )
])
```

### 2.3. FastAPI AI Endpoints
- **`GET /health`**: Returns `{ "status": "healthy", "model": "MobileNetV2", "device": "cpu", "supported_classes": 38, "supported_crops_count": 14, "confidence_threshold": 60.0 }`.
- **`GET /crops`**: Returns `{ "crops": ["Apple", ...], "count": 14 }` derived directly from `ai-services/model/class_names.json`.
- **`GET /model-info`**: Returns architecture (`torchvision.models.mobilenet_v2`), `input_size`, `num_classes`, `class_names`, `supported_crops`, `confidence_threshold`, `gradcam_supported`, `gradcam_target_layer` (`features[-1]`), and `model_loaded`.
- **`POST ${AI_SERVICE_URL}/predict?gradcam=false|true&crop=<optional>`**:
  - **Content-Type**: `multipart/form-data` (field: `file`)
  - **Query Parameters**:
    - `gradcam` (boolean, default `false`) — when `true`, computes Grad-CAM activations/gradients on `model.features[-1]` under a thread lock and embeds a thermal PNG heatmap overlay (`heatmap_base64`).
    - `crop` (optional string) — when provided, restricts the softmax probability vector to classes belonging to that crop (derived from `class_names.json`) and renormalizes; returns HTTP `400` for unsupported crops.
  - **Environment Variable**: `CONFIDENCE_THRESHOLD` (default `60.0`) sets `low_confidence: true` when top-1 confidence is below threshold.
  - **JSON Response Format**:
```json
{
  "disease": "Tomato___Bacterial_spot",
  "confidence": 98.42,
  "recommendation": "Apply copper hydroxide sprays mixed with mancozeb. Avoid handling plants when wet.",
  "top_predictions": [
    { "disease": "Tomato___Bacterial_spot", "confidence": 98.42, "recommendation": "..." },
    { "disease": "Tomato___Early_blight", "confidence": 1.12, "recommendation": "..." },
    { "disease": "Tomato___Target_Spot", "confidence": 0.28, "recommendation": "..." }
  ],
  "low_confidence": false,
  "confidence_threshold": 60.0,
  "selected_crop": "Tomato",
  "crop_filter_applied": true,
  "heatmap_base64": "iVBORw0KGgoAAA..."
}
```

### 2.4. Honest Evaluation (`evaluate.py`) & Lab vs. Field Gap
- **Domain gap note**: `mobilenetv2_plant.pth` was trained on clean, lab-lit PlantVillage leaf images; real field photos under variable sunlight, angles, or cluttered soil backgrounds often score lower without domain-specific fine-tuning or crop filtering.
- **Standalone Evaluation Script**: Run `python evaluate.py --data eval_data --output model/evaluation_report.json` inside `ai-services/` after placing labeled sample folders under `ai-services/eval_data/<ClassName>/*.jpg`. The script evaluates both unfiltered predictions and crop-filtered predictions using `torch` and `numpy` only (no heavy dependencies) and emits per-class precision/recall/support and confusion counts, which the Admin **Model Evaluation** dashboard renders directly when present (never fabricated).

### 2.4. Remedy Lookup, Localization & Reporting
FastAPI looks up English treatment guidance from [`ai-services/utils/remedies.py`](../ai-services/utils/remedies.py). If `recommendation` is empty, Spring Boot's `CropImageAnalysisService` provides a fallback recommendation, persists `top_predictions_json`, `low_confidence`, and `heatmap_base64` via Flyway migration `V2`, localizes disease remedies for `en`/`hi`/`te` via `LocalizationService`, and generates downloadable PDF reports with `PdfReportService`.

---

## 3. RAG AI Assistant Architecture

```
User Query ---> RagVectorSearchService ---> Extract Top Chunks ---> LlmService ---> Response
                        |
            KnowledgeBase & Chunks
```

### 3.1. Knowledge Ingestion & Vector Indexing
1. Admins upload domain agronomy articles/guidance into `KnowledgeDocument`.
2. Content is split into chunks of ~300 words with overlapping windows.
3. Chunks are stored in `KnowledgeChunk` tables in MySQL.

### 3.2. Vector Retrieval Engine
- `RagVectorSearchService` analyzes user queries against indexed knowledge chunks using TF-IDF term weighting and Jaccard similarity algorithms.
- Re-ranks and extracts top 3 most relevant knowledge context snippets.

### 3.3. Language Model Synthesis & Fallback RAG Mode
- `LlmService` reads `llm.api.key` (`LLM_API_KEY`), `llm.api.url` (`LLM_API_URL`), and `llm.model` (`LLM_MODEL`) from `application.properties` (all defaulting to empty strings when unset).
- When `LLM_API_KEY` is configured, `LlmService` sends the retrieved RAG context and system prompt to the external OpenAI-compatible chat completions endpoint (defaulting URL to `https://api.openai.com/v1/chat/completions` and model to `gpt-3.5-turbo` if `LLM_API_URL` / `LLM_MODEL` are blank).
- **Fallback RAG Mode**: When `LLM_API_KEY` is empty/unset—or if an external LLM request fails—`LlmService` automatically switches to its built-in deterministic agronomic RAG fallback response, returning the top matched `KnowledgeChunk` snippets and actionable farming guidance without requiring any external LLM API key.

