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

### 2.1. Health, Actuator & Authentication (`/api/health`, `/actuator`, `/api/auth`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public (`permitAll`) | Liveness/health check (`{"status":"UP"}`) |
| `GET` | `/actuator/health` | Public (`permitAll`) | Spring Boot Actuator health endpoint (`show-details=when_authorized`) |
| `GET` | `/actuator/info`, `/actuator/metrics` | `ADMIN` | Spring Boot Actuator operational info and metrics |
| `POST` | `/api/auth/register` | Public (`permitAll`) | Register a new `FARMER` account (`EXPERT`/`ADMIN`/unknown roles ignored and downgraded to `FARMER`; password `>= 8` chars with letter + digit; rate-limited `429`) |
| `POST` | `/api/auth/login` | Public (`permitAll`) | Authenticate user and return JWT + user details (rate-limited `429`) |
| `GET` | `/api/auth/me` | Authenticated | Return current authenticated user metadata |

### 2.2. Farmer Profile (`/api/farmer`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/farmer/profile` | Authenticated | Get current farmer profile |
| `PUT` | `/api/farmer/profile` | Authenticated | Update farmer profile details |

### 2.3. Farm & Weather Management (`/api/farms`, `/api/weather`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/farms` | Authenticated | Create a new farm (supports optional `latitude`/`longitude`) owned by current user |
| `GET` | `/api/farms` | Authenticated | List current user's farms (paginated `?page=&size=&sort=`) |
| `GET` | `/api/farms/{id}` | Authenticated | Get farm by ID (owner verified) |
| `PUT` | `/api/farms/{id}` | Authenticated | Update farm details (owner verified) |
| `DELETE` | `/api/farms/{id}` | Authenticated | Delete a farm (owner verified) |
| `GET` | `/api/weather` | Authenticated | Fetch Open-Meteo 7-day forecast & current weather for `?farmId=` (cached, fallback-safe) |

### 2.4. Crop Management (`/api/crops`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/crops` | Authenticated | Add crop to farm (`?farmId=` or `crop.farm.id`) |
| `GET` | `/api/crops` | Authenticated | List user crops (paginated, optional `?farmId=`) |
| `GET` | `/api/crops/farm/{farmId}` | Authenticated | List paginated crops for a specific farm |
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
| `GET` | `/api/irrigation/advice` | Authenticated | Weather-aware irrigation guidance for `?farmId=` (localized via `?lang=` or `Accept-Language`) |
| `PUT` | `/api/irrigation/{id}` | Authenticated | Update an irrigation record |

### 2.6. Crop Recommendations (`/api/recommendations`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/recommendations` | Authenticated | Run agronomic rule engine (supports `useLiveWeather=true`, `farmId`, `?lang=` / `Accept-Language`) |
| `GET` | `/api/recommendations` | Authenticated | Retrieve current user's paginated recommendation history |

### 2.7. Crop Leaf Disease Image Analysis (`/api/crop-image`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/crop-image/crops` | Authenticated | Return the 14 supported canonical crop names from AI service (cached with fallback) |
| `POST` | `/api/crop-image/analyze` | Authenticated | Upload JPG/JPEG/PNG image (`<= 5 MB`, rate-limited, `?gradcam=true`, `?crop=<name>`, `?lang=`) returning Top-3, `lowConfidence`, `selectedCrop`, `cropFilterApplied`, and `heatmapBase64` (`503` + `Retry-After` when AI wakes up) |
| `POST` | `/api/crop-image/{id}/feedback` | Authenticated (owner) | Save farmer scan correctness feedback (`isCorrect`, optional `actualDisease`) |
| `POST` | `/api/ai/warmup` | Authenticated | Asynchronously probe AI service `/health` (short timeout, rate-limited `429`) returning `{"state":"ready" \| "warming"}` |
| `GET` | `/api/crop-image/history` | Authenticated | Retrieve paginated analysis history with optional `?disease=&crop=&from=&to=&lang=` filters |
| `GET` | `/api/crop-image/history/summary` | Authenticated | Aggregate disease frequencies and confidence trends for charts (same filters as `/history`) |
| `GET` | `/api/crop-image/{id}/report` | Authenticated | Download OpenPDF diagnostic report (`application/pdf`) for an owned analysis |

### 2.8. Expert Q&A (`/api/expert/queries`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/expert/queries` | `FARMER`, `EXPERT`, `ADMIN` | Submit a new question ticket |
| `GET` | `/api/expert/queries/my` | `FARMER`, `EXPERT`, `ADMIN` | List current user's submitted tickets |
| `GET` | `/api/expert/queries/{id}` | `FARMER` (own only), `EXPERT`, `ADMIN` | Read query details (`403` if farmer queries another farmer's ID) |
| `GET` | `/api/expert/queries` | `EXPERT`, `ADMIN` | List paginated expert queries (`?page=&size=&sort=`) |
| `GET` | `/api/expert/queries/available` | `EXPERT`, `ADMIN` | List paginated `PENDING` queries awaiting response |
| `PUT` | `/api/expert/queries/{id}/respond` | `EXPERT`, `ADMIN` | Publish response and mark `ANSWERED` |
| `PUT` | `/api/expert/queries/{id}/status` | `EXPERT`, `ADMIN` | Update ticket status |

### 2.9. RAG AI Assistant (`/api/assistant`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/assistant/chat` | Authenticated | Send question (`question`, optional `conversationId`) to RAG assistant (rate-limited `429`) |
| `GET` | `/api/assistant/conversations` | Authenticated | List user's conversations |
| `GET` | `/api/assistant/conversations/{id}/messages` | Authenticated | Get full message history for a conversation |

### 2.10. Administration (`/api/admin`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/users` | `ADMIN` | List paginated users (optional `?role=&page=&size=&sort=`) |
| `PUT` | `/api/admin/users/{id}/role` | `ADMIN` | Promote/change a user's role (`FARMER`, `EXPERT`, `ADMIN`; blocks self-demotion and removing the last `ADMIN`) |
| `GET` | `/api/admin/analytics` | `ADMIN` | Retrieve platform-wide counts, `usersByRole`, `analysesPerDay`, and `topDiseases` |
| `GET` | `/api/admin/model-evaluation` | `ADMIN` | Retrieve real farmer feedback counts, agreement rate, recent feedback, and optional `evaluate.py` JSON metrics (`offlineEvaluationAvailable: false` if missing) |
| `POST` | `/api/admin/knowledge` | `ADMIN` | Add and index a RAG knowledge document |
| `GET` | `/api/admin/knowledge` | `ADMIN` | List paginated knowledge documents (`?page=&size=&sort=`) |
| `GET` | `/api/admin/knowledge/{id}` | `ADMIN` | Get knowledge document by ID |
| `DELETE` | `/api/admin/knowledge/{id}` | `ADMIN` | Delete knowledge document and its chunks |

### 2.11. Voice-First Home, Spray Timing & Alerts (Phase G)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `PATCH` | `/api/farmer/preferences` | Authenticated | Persist `lowLiteracyMode` and `preferredLanguage` |
| `GET` | `/api/advice/spray-window` | Authenticated (owner farm) | 72-hour `GREEN`/`YELLOW`/`RED` spray windows, 6h washout lookahead, and En/Hi/Te `"rain tomorrow"` answer |
| `GET` | `/api/voice/capabilities` | Authenticated | Discover active voice provider (`browser` default, `bhashini`/`openai` opt-in) |
| `POST` | `/api/voice/query` | Authenticated | En/Hi/Te intent router or transient RAG answer (no transcript logging, rate-limited `429`) |
| `POST` | `/api/voice/asr`, `/translate`, `/tts` | Authenticated | Optional Bhashini proxy (`503` fallback when `BHASHINI_ENABLED=false`, rate-limited `429`) |
| `GET` | `/api/alerts` | Authenticated | Unified prioritized alerts (`RED`/`YELLOW`/`GREEN`) across spray, irrigation, harvest, scans, expert, schemes |
| `POST` | `/api/alerts/dismiss` | Authenticated | Persist alert dismissal cleanly per user |
| `GET` | `/api/brief/today` | Authenticated | Spoken-ready daily farm briefing (`spokenText` + section summaries) |

### 2.12. Schemes, MSP & Crop Loss Verification (Phase H)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/schemes/matched` | Authenticated | Match active schemes against farmer profile, summed farms, crops, and seasons (`ELIGIBLE`/`NEEDS_PROFILE`/`INELIGIBLE`) |
| `GET` | `/api/msp` | Authenticated | List admin-verified MSP records (empty by default until admin adds official rates) |
| `GET/POST/PUT/DELETE` | `/api/admin/schemes`, `/api/admin/schemes/import-csv`, `/api/admin/msp` | `ADMIN` | CRUD and CSV import for schemes & verified MSP |
| `POST` | `/api/loss-reports` | Authenticated | Create crop loss dossier draft with `Asia/Kolkata` IST server timestamp |
| `POST` | `/api/loss-reports/{id}/photos` | Authenticated (owner) | Upload JPG/PNG (`<=5MB`, magic bytes + WebCrypto SHA-256 verified before `1600px` EXIF-strip; max 10/report, 50MB/user quota) |
| `POST` | `/api/loss-reports/{id}/finalize` | Authenticated (owner) | Seal canonical `reportSha256` fingerprint |
| `GET` | `/api/loss-reports/{id}/pdf` | Authenticated (owner) | Download OpenPDF + `zxing-core` QR verification dossier (`tamper-evident, not tamper-proof`) |
| `GET` | `/api/public/verify/{reportId}` | Public (`permitAll`, rate-limited) | Return non-PII SHA-256 integrity proof (indistinguishable `404` on unknown/draft IDs) |

### 2.13. Equipment Marketplace & Shared Harvest Pooling (Phase I)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` / `POST` | `/api/equipment`, `/api/equipment/mine` | Authenticated | Search equipment by district, type, date, Haversine distance, or publish listing |
| `POST` | `/api/equipment/{id}/book` | Authenticated | Request rental booking (blocks self-booking; computes server INR estimate) |
| `POST` | `/api/equipment/bookings/{id}/respond` | Authenticated (participant) | `ACCEPT` (row-locked double-booking guard `409`), `DECLINE`, `COMPLETE`, `CANCEL`; reveals phones ONLY once `ACCEPTED`/`COMPLETED` |
| `POST` | `/api/equipment/bookings/{id}/rate` | Authenticated (renter) | Submit 1–5 rating on `COMPLETED` booking |
| `POST` | `/api/equipment/{id}/report` | Authenticated | Flag listing for admin moderation |
| `GET` / `POST` | `/api/pools`, `/api/pools/{id}/join` | Authenticated | Match harvest truck pools (`±3d`, district/market) and compute proportional INR cost split |
| `GET` / `POST` | `/api/admin/moderation/**` | `ADMIN` | List reported listings, toggle `ACTIVE`/`HIDDEN`/`REMOVED`, ban/unban abusive accounts |
| `GET` | `/api/public/status` | Public (rate-limited) | Lightweight status + AI warmup indicator (`{"status":"UP","aiState":"ready|warming"}`) used by public landing page |
| `POST` | `/api/admin/schemes/import-drafts` | `ADMIN` | Import bundled reference schemes from `docs/DATA-DRAFTS/schemes-draft.json` in hidden `DRAFT` state |
| `POST` | `/api/admin/schemes/{id}/verify-activate` | `ADMIN` | Activate a draft or re-verify a stale scheme after explicit official-portal confirmation checkbox (`confirmedOfficialSource: true`) |

*(Total documented Spring Boot endpoints verified by `EndpointInventoryAndSecurityTests`: **99**.)*

---

## 3. AI Microservice Endpoints (`ai-services/`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/` | Active service status banner |
| `GET` | `/health` | Health check returning model name, device (`cpu`), supported class count (`38`), `supported_crops_count` (`14`), and `confidence_threshold` |
| `GET` | `/crops` | List the 14 canonical crops derived from `class_names.json` (`crops`, `count`) |
| `GET` | `/model-info` | Architecture metadata, `input_size`, `class_names`, `supported_crops`, threshold, and `gradcam_target_layer` |
| `POST` | `/predict` | Accepts `multipart/form-data` (`file`) and optional `?gradcam=true&crop=<name>`; restricts/renormalizes softmax when `?crop=` is given (`400` on unknown crop), returning top-1, `top_predictions` (top 3), `low_confidence`, `crop_filter_applied`, `selected_crop`, and `heatmap_base64` |
