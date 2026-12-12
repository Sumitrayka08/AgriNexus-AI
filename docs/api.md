# AgriNexus AI - REST API Documentation

## 1. Swagger / OpenAPI & Authentication
- **Swagger UI**: `/swagger-ui/index.html` (includes **Authorize** button for `bearerAuth` HTTP Bearer JWT)
- **OpenAPI JSON**: `/v3/api-docs`
- **Public Health Check**: `GET /api/health` → `{"status":"UP"}`

All protected endpoints require an HTTP Bearer token:
`Authorization: Bearer <jwt-token>`

Unauthenticated requests return JSON `401 Unauthorized`; insufficient role or cross-farmer access returns JSON `403 Forbidden`.

---

## 2. API Endpoint Reference

### 2.1. Health & Authentication (`/api/health`, `/api/auth`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public (`permitAll`) | Liveness/health check (`{"status":"UP"}`) |
| `POST` | `/api/auth/register` | Public (`permitAll`) | Register a new `FARMER` or `EXPERT` user (`ADMIN` blocked) and return JWT |
| `POST` | `/api/auth/login` | Public (`permitAll`) | Authenticate user and return JWT + user details |
| `GET` | `/api/auth/me` | Authenticated | Return current authenticated user metadata |

### 2.2. Farmer Profile (`/api/farmer`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/farmer/profile` | Authenticated | Get current farmer profile |
| `PUT` | `/api/farmer/profile` | Authenticated | Update farmer profile details |

### 2.3. Farm Management (`/api/farms`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/farms` | Authenticated | Create a new farm owned by current user |
| `GET` | `/api/farms` | Authenticated | List all farms owned by current user |
| `GET` | `/api/farms/{id}` | Authenticated | Get farm by ID (owner verified) |
| `PUT` | `/api/farms/{id}` | Authenticated | Update farm details (owner verified) |
| `DELETE` | `/api/farms/{id}` | Authenticated | Delete a farm (owner verified) |

### 2.4. Crop Management (`/api/crops`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/crops` | Authenticated | Add crop to farm (`?farmId=` or `crop.farm.id`) |
| `GET` | `/api/crops` | Authenticated | List user crops (optional `?farmId=`) |
| `GET` | `/api/crops/farm/{farmId}` | Authenticated | List crops for a specific farm |
| `GET` | `/api/crops/{id}` | Authenticated | Get crop by ID (owner verified) |
| `PUT` | `/api/crops/{id}` | Authenticated | Update crop details/status |
| `DELETE` | `/api/crops/{id}` | Authenticated | Delete crop record |

### 2.5. Soil & Irrigation (`/api/soil`, `/api/irrigation`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/soil` | Authenticated | Save soil test record (`?farmId=` or `farm.id`) |
| `GET` | `/api/soil/farm/{farmId}` | Authenticated | Get soil test records for a farm |
| `PUT` | `/api/soil/{id}` | Authenticated | Update a soil record |
| `POST` | `/api/irrigation` | Authenticated | Save irrigation record (`?farmId=` or `farm.id`) |
| `GET` | `/api/irrigation/farm/{farmId}` | Authenticated | Get irrigation records for a farm |
| `PUT` | `/api/irrigation/{id}` | Authenticated | Update an irrigation record |

### 2.6. Crop Recommendations (`/api/recommendations`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/recommendations` | Authenticated | Run agronomic rule engine using N, P, K, pH, temperature, humidity, rainfall |
| `GET` | `/api/recommendations` | Authenticated | Retrieve current user's recommendation history |

### 2.7. Crop Leaf Disease Image Analysis (`/api/crop-image`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/crop-image/analyze` | Authenticated | Upload JPG/JPEG/PNG image (`<= 5 MB`, validated via extension, MIME & magic bytes) |
| `GET` | `/api/crop-image/history` | Authenticated | Retrieve past image analysis logs |

### 2.8. Expert Q&A (`/api/expert/queries`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/expert/queries` | `FARMER`, `EXPERT`, `ADMIN` | Submit a new question ticket |
| `GET` | `/api/expert/queries/my` | `FARMER`, `EXPERT`, `ADMIN` | List current user's submitted tickets |
| `GET` | `/api/expert/queries/{id}` | `FARMER` (own only), `EXPERT`, `ADMIN` | Read query details (`403` if farmer queries another farmer's ID) |
| `GET` | `/api/expert/queries` | `EXPERT`, `ADMIN` | List all expert queries |
| `GET` | `/api/expert/queries/available` | `EXPERT`, `ADMIN` | List `PENDING` queries awaiting response |
| `PUT` | `/api/expert/queries/{id}/respond` | `EXPERT`, `ADMIN` | Publish response and mark `ANSWERED` |
| `PUT` | `/api/expert/queries/{id}/status` | `EXPERT`, `ADMIN` | Update ticket status |

### 2.9. RAG AI Assistant (`/api/assistant`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/assistant/chat` | Authenticated | Send question (`question`, optional `conversationId`) to RAG assistant |
| `GET` | `/api/assistant/conversations` | Authenticated | List user's conversations |
| `GET` | `/api/assistant/conversations/{id}/messages` | Authenticated | Get full message history for a conversation |

### 2.10. Administration (`/api/admin`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/users` | `ADMIN` | List users (optional `?role=`) |
| `PUT` | `/api/admin/users/{id}/role` | `ADMIN` | Update a user's role |
| `GET` | `/api/admin/analytics` | `ADMIN` | Retrieve platform-wide counts & analytics |
| `POST` | `/api/admin/knowledge` | `ADMIN` | Add and index a RAG knowledge document |
| `GET` | `/api/admin/knowledge` | `ADMIN` | List all knowledge documents |
| `GET` | `/api/admin/knowledge/{id}` | `ADMIN` | Get knowledge document by ID |
| `DELETE` | `/api/admin/knowledge/{id}` | `ADMIN` | Delete knowledge document and its chunks |

---

## 3. AI Microservice Endpoints (`ai-services/`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/` | Active service status banner |
| `GET` | `/health` | Health check returning model name, device (`cpu`), and supported class count (`38`) |
| `POST` | `/predict` | Accepts `multipart/form-data` (`file`) and returns `{ "disease", "confidence", "recommendation" }` |
