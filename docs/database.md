# AgriNexus AI - Database Documentation

## 1. Overview
The database layer of **AgriNexus AI** is powered by **MySQL 8.x** and managed via **Spring Data JPA** with **Hibernate ORM**. The database is named `agrinexus_db`.

> **Schema Management Note:** `spring.jpa.hibernate.ddl-auto=update` is intended for local development only. For production environments, use **Flyway** versioned SQL migrations (`database/schema.sql` as baseline) together with `spring.jpa.hibernate.ddl-auto=validate`.

---

## 2. Entity Relationship Diagram (ERD) Overview

```
+----------------+       1:1       +------------------+
|     users      |--------------->|  farmer_profiles |
+----------------+                 +------------------+
    |         \
    | 1:N      \ 1:N
    v           v
+-------+   +-------------------+
| farms |   | expert_queries    |
+-------+   +-------------------+
    |
    | 1:N
    +--------------+-----------------------+
    |              |                       |
    v              v                       v
+-------+   +------------------+   +-----------------------+
| crops |   | soil_information |   | irrigation_information|
+-------+   +------------------+   +-----------------------+
```

---

## 3. Database Schema & Tables Description

### 3.1. `users`
Stores system user accounts across all roles.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `name` (VARCHAR(255), Not Null)
- `email` (VARCHAR(255), Unique, Not Null)
- `password` (VARCHAR(255), BCrypt Hashed, Not Null)
- `role` (ENUM / VARCHAR(50): `FARMER`, `EXPERT`, `ADMIN`, Not Null)
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.2. `farmer_profiles`
Extended profile information for farmer users.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `user_id` (BIGINT, Foreign Key referencing `users.id`, Unique)
- `phone` (VARCHAR(20))
- `address` (VARCHAR(255))
- `state` (VARCHAR(100))
- `district` (VARCHAR(100))
- `village` (VARCHAR(100))
- `land_area` (DOUBLE)
- `preferred_language` (VARCHAR(50))

### 3.3. `farms`
Registered agricultural land parcels managed by farmers.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `user_id` (BIGINT, Foreign Key referencing `users.id`)
- `farm_name` (VARCHAR(255), Not Null)
- `location` (VARCHAR(255))
- `area` (DOUBLE)
- `soil_type` (VARCHAR(100))
- `irrigation_type` (VARCHAR(100))
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.4. `crops`
Crops cultivated on specific farms.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `farm_id` (BIGINT, Foreign Key referencing `farms.id`)
- `crop_name` (VARCHAR(255), Not Null)
- `variety` (VARCHAR(100))
- `planting_date` (DATE)
- `expected_harvest_date` (DATE)
- `season` (VARCHAR(50))
- `status` (VARCHAR(50): `PLANTED`, `GROWING`, `HARVESTED`, etc.)
- `notes` (TEXT)
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.5. `soil_information`
Detailed soil test and composition records linked to a farm.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `farm_id` (BIGINT, Foreign Key referencing `farms.id`)
- `soil_type` (VARCHAR(100))
- `ph` (DOUBLE)
- `nitrogen` (DOUBLE)
- `phosphorus` (DOUBLE)
- `potassium` (DOUBLE)
- `organic_matter` (DOUBLE)
- `moisture` (DOUBLE)
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.6. `irrigation_information`
Water management and schedule records for a farm.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `farm_id` (BIGINT, Foreign Key referencing `farms.id`)
- `irrigation_type` (VARCHAR(100))
- `frequency` (VARCHAR(100))
- `water_source` (VARCHAR(100))
- `last_irrigation_date` (DATE)
- `next_irrigation_date` (DATE)
- `notes` (TEXT)
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.7. `crop_recommendations`
History of crop recommendations requested by farmers.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `user_id` (BIGINT, Foreign Key referencing `users.id`)
- `soil_type` (VARCHAR(100))
- `ph` (DOUBLE)
- `nitrogen` (DOUBLE)
- `phosphorus` (DOUBLE)
- `potassium` (DOUBLE)
- `temperature` (DOUBLE)
- `humidity` (DOUBLE)
- `rainfall` (DOUBLE)
- `location` (VARCHAR(100))
- `season` (VARCHAR(50))
- `recommended_crop` (VARCHAR(255))
- `confidence` (DOUBLE)
- `reason` (TEXT)
- `guidance` (TEXT)
- `created_at` (DATETIME)

### 3.8. `crop_image_analyses`
Log of AI leaf disease image diagnostic results.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `user_id` (BIGINT, Foreign Key referencing `users.id`)
- `image_name` (VARCHAR(255))
- `disease` (VARCHAR(255))
- `confidence` (DOUBLE)
- `recommendation` (TEXT)
- `created_at` (DATETIME)

### 3.9. `expert_queries`
Q&A ticket support connecting farmers with agricultural experts.
- `id` (BIGINT, Primary Key, Auto-Increment)
- `farmer_id` (BIGINT, Foreign Key referencing `users.id`)
- `expert_id` (BIGINT, Foreign Key referencing `users.id`, Nullable)
- `question` (TEXT, Not Null)
- `response` (TEXT)
- `status` (VARCHAR(50): `PENDING`, `IN_PROGRESS`, `ANSWERED`, `CLOSED`)
- `created_at` (DATETIME)
- `updated_at` (DATETIME)

### 3.10. `knowledge_documents` & `knowledge_chunks`
RAG Knowledge Base documents and vector chunks.
- **`knowledge_documents`**: `id`, `title`, `category`, `content`, `author`, `created_at`, `updated_at`
- **`knowledge_chunks`**: `id`, `document_id`, `chunk_index`, `chunk_text`, `created_at`

### 3.11. `assistant_conversations` & `assistant_messages`
Chat history for the RAG AI Farming Assistant.
- **`assistant_conversations`**: `id`, `user_id`, `title`, `created_at`, `updated_at`
- **`assistant_messages`**: `id`, `conversation_id`, `sender` (`USER`/`ASSISTANT`), `message`, `created_at`

---

## 4. Referential Integrity Constraints
- Foreign keys maintain cascades or restricted deletes where appropriate (`ON DELETE CASCADE` for user profile and farm child entities).
- Unique constraint enforced on `users.email`.

