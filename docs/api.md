# AgriNexus AI - REST API Documentation

## 1. Authentication & Authorization Protocols
All protected endpoints require HTTP Bearer JWT Authentication in the request header:
`Authorization: Bearer <jwt-token>`

---

## 2. API Endpoint Reference

### 2.1. Authentication (`/api/auth`)
| Method | Endpoint | Access | Description | Payload Example |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Register a new user (`FARMER` default) | `{"name":"John", "email":"john@test.com", "password":"secret"}` |
| `POST` | `/api/auth/login` | Public | Authenticate user & return JWT token | `{"email":"john@test.com", "password":"secret"}` |

### 2.2. Farmer Profile (`/api/farmer/profile`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/farmer/profile` | FARMER | Get current authenticated farmer profile |
| `PUT` | `/api/farmer/profile` | FARMER | Update farmer profile details (phone, state, district, village, land area, language) |

### 2.3. Farm Management (`/api/farms`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/farms` | FARMER | Create a new farm |
| `GET` | `/api/farms` | FARMER | Get all farms belonging to authenticated farmer |
| `GET` | `/api/farms/{id}` | FARMER | Get specific farm details by ID |
| `PUT` | `/api/farms/{id}` | FARMER | Update specific farm details |
| `DELETE` | `/api/farms/{id}` | FARMER | Delete a farm record |

### 2.4. Crop Management (`/api/crops`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/crops` | FARMER | Add crop to farm (`farmId` parameter) |
| `GET` | `/api/crops` | FARMER | Get all crops for authenticated farmer |
| `GET` | `/api/crops/farm/{farmId}` | FARMER | Get crops for specific farm |
| `PUT` | `/api/crops/{id}` | FARMER | Update crop details/status |
| `DELETE` | `/api/crops/{id}` | FARMER | Delete crop record |

### 2.5. Soil Information (`/api/soil`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/soil` | FARMER | Add/update soil test record for a farm |
| `GET` | `/api/soil/farm/{farmId}` | FARMER | Get latest soil information for a farm |

### 2.6. Irrigation Information (`/api/irrigation`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/irrigation` | FARMER | Save irrigation details for a farm |
| `GET` | `/api/irrigation/farm/{farmId}` | FARMER | Get irrigation record for a farm |

### 2.7. AI Crop Recommendation (`/api/recommendations`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/recommendations` | FARMER | Get AI crop recommendation based on N, P, K, pH, climate parameters |
| `GET` | `/api/recommendations/history` | FARMER | View historical recommendations |

### 2.8. AI Crop Image Disease Analysis (`/api/crop-image`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/crop-image/analyze` | FARMER | Upload leaf image (`multipart/form-data`) for AI disease diagnosis |
| `GET` | `/api/crop-image/history` | FARMER | Retrieve past image diagnostic logs |

### 2.9. Expert Query Ticket Support (`/api/expert-queries`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/expert-queries` | FARMER | Submit new question ticket to agricultural experts |
| `GET` | `/api/expert-queries/my-queries` | FARMER | View farmer's submitted tickets |
| `GET` | `/api/expert-queries/open` | EXPERT, ADMIN | List all open query tickets needing resolution |
| `PUT` | `/api/expert-queries/{id}/respond` | EXPERT, ADMIN | Submit response and update ticket status |

### 2.10. AI Assistant RAG (`/api/assistant`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/assistant/chat` | Authenticated | Send user prompt to RAG AI assistant |
| `GET` | `/api/assistant/conversations` | Authenticated | List previous assistant chat conversations |
| `GET` | `/api/assistant/conversations/{id}` | Authenticated | Get full message transcript for conversation |

### 2.11. Admin Administration (`/api/admin`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/users` | ADMIN | Get list of registered users |
| `PUT` | `/api/admin/users/{id}/role` | ADMIN | Modify user role |
| `GET` | `/api/admin/analytics` | ADMIN | Real-time platform analytics & statistics |
| `POST` | `/api/admin/knowledge` | ADMIN | Add document to RAG knowledge base |
| `GET` | `/api/admin/knowledge` | ADMIN | List knowledge base documents |

