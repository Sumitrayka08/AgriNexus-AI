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

### 2.3. FastAPI AI Endpoint
- **URL**: `POST ${AI_SERVICE_URL}/predict` (e.g. `http://localhost:8000/predict` locally)
- **Content-Type**: `multipart/form-data` (field: `file`)
- **JSON Response Format**:
```json
{
  "disease": "Tomato___Bacterial_spot",
  "confidence": 98.42,
  "recommendation": "Apply copper hydroxide sprays mixed with mancozeb. Avoid handling plants when wet."
}
```

### 2.4. Remedy Recommendation Generation
FastAPI looks up treatment guidance from [`ai-services/utils/remedies.py`](../ai-services/utils/remedies.py). If `recommendation` is empty, Spring Boot's `CropImageAnalysisService` provides a local fallback recommendation before saving to MySQL (`crop_image_analysis`).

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

