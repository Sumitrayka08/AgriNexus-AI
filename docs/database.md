# AgriNexus AI - Database Documentation

## 1. Overview
The database layer of **AgriNexus AI** is powered by **MySQL 8.x** and managed via **Spring Data JPA** with **Hibernate ORM**. The database is named `agrinexus_db`, with schema evolution managed by **Flyway** (`backend/src/main/resources/db/migration/`).

> **Migrations & Profiles:**
> - **`V1__baseline_schema.sql`**: Initial 13-table baseline (`spring.flyway.baseline-on-migrate=true` so existing MySQL instances are adopted safely).
> - **`V2__add_analysis_details.sql`**: Adds `top_predictions_json`, `low_confidence`, and `heatmap_base64` columns to `crop_image_analysis`.
> - **`V3__add_farm_coordinates.sql`**: Adds `latitude` and `longitude` columns to `farms`.
> - **`V4__add_scan_crop_and_feedback.sql`**: Adds nullable `selected_crop` column to `crop_image_analysis` and creates the `scan_feedback` table for farmer accuracy feedback.
> - **`dev` profile**: Uses `spring.jpa.hibernate.ddl-auto=update` and automatically falls back to in-memory H2 (`MODE=MySQL`) when `DEV_H2_FALLBACK_ENABLED=true` and MySQL is unreachable.
> - **`prod` profile**: Uses `spring.jpa.hibernate.ddl-auto=validate` strictly against Flyway-managed schema.
> - A standalone schema snapshot (`database/schema.sql`) and dev seed script (`database/seed-dev.sql`) also live under [`database/`](../database).

---

## 2. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    users ||--o| farmer_profiles : "has profile"
    users ||--o{ farms : "owns"
    users ||--o{ crop_recommendations : "requests"
    users ||--o{ crop_image_analysis : "uploads"
    users ||--o{ expert_queries : "asks (farmer_id)"
    users ||--o{ expert_queries : "answers (expert_id)"
    users ||--o{ assistant_conversations : "starts"
    farms ||--o{ crops : "grows"
    farms ||--o{ soil_information : "records"
    farms ||--o{ irrigation : "schedules"
    knowledge_documents ||--o{ knowledge_chunks : "splits into"
    assistant_conversations ||--o{ assistant_messages : "contains"
```

---

## 3. Tables Summary (13 Tables)

- **`users`**: `id`, `name`, `email` (unique), `password` (BCrypt), `role` (`FARMER` / `EXPERT` / `ADMIN`), `phone`, `created_at`, `updated_at`.
- **`farmer_profiles`**: `id`, `user_id` (unique FK → `users.id`), `phone`, `address`, `state`, `district`, `village`, `land_area`, `preferred_language`, `location`, `land_size`, `soil_type`, `preferred_crops`.
- **`farms`**: `id`, `farm_name`, `location`, `area`, `soil_type`, `irrigation_method`, `latitude` (`V3`), `longitude` (`V3`), `user_id` (FK → `users.id`).
- **`crops`**: `id`, `crop_name`, `variety`, `season`, `sowing_date`, `expected_harvest_date`, `status`, `notes`, `farm_id` (FK → `farms.id`), `created_at`, `updated_at`.
- **`soil_information`**: `id`, `farm_id` (FK → `farms.id`), `soil_type`, `ph`, `nitrogen`, `phosphorus`, `potassium`, `organic_matter`, `moisture`, `created_at`, `updated_at`.
- **`irrigation`**: `id`, `farm_id` (FK → `farms.id`), `irrigation_type`, `frequency`, `water_source`, `last_irrigation_date`, `next_irrigation_date`, `notes`, `created_at`, `updated_at`.
- **`crop_recommendations`**: `id`, `user_id` (FK → `users.id`), `soil_type`, `nitrogen`, `phosphorus`, `potassium`, `temperature`, `humidity`, `ph`, `rainfall`, `location`, `season`, `recommended_crop`, `confidence_score`, `reason`, `guidance`, `created_at`.
- **`crop_image_analysis`**: `id`, `user_id` (FK → `users.id`), `image_name` (server-generated UUID filename), `disease`, `confidence`, `recommendation`, `top_predictions_json` (`V2`), `low_confidence` (`V2`), `heatmap_base64` (`V2`), `selected_crop` (`V4`), `created_at`.
- **`scan_feedback`** (`V4`): `id`, `analysis_id` (unique FK → `crop_image_analysis.id`), `user_id` (FK → `users.id`), `is_correct`, `actual_disease`, `created_at`, `updated_at`.
- **`expert_queries`**: `id`, `farmer_id` (FK → `users.id`), `expert_id` (nullable FK → `users.id`), `question`, `response`, `status` (`PENDING` / `IN_PROGRESS` / `ANSWERED` / `CLOSED`), `created_at`, `updated_at`.
- **`knowledge_documents`**: `id`, `title`, `category`, `content` (`LONGTEXT`), `source`, `created_at`, `updated_at`.
- **`knowledge_chunks`**: `id`, `document_id` (FK → `knowledge_documents.id`), `chunk_text`, `chunk_index`, `embedding_data`.
- **`assistant_conversations`**: `id`, `user_id` (FK → `users.id`), `title`, `created_at`.
- **`assistant_messages`**: `id`, `conversation_id` (FK → `assistant_conversations.id`), `sender` (`USER` / `ASSISTANT`), `message_text` (`LONGTEXT`), `sources_used`, `created_at`.
