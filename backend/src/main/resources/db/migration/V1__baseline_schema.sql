-- ============================================================
-- V1 Baseline Schema for AgriNexus AI (agrinexus_db)
-- Adopted via Flyway (baseline-on-migrate=true)
-- ============================================================

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    phone VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_email (email),
    INDEX idx_user_role (role)
);

-- 2. FARMER PROFILES TABLE
CREATE TABLE IF NOT EXISTS farmer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    phone VARCHAR(255),
    address VARCHAR(255),
    state VARCHAR(255),
    district VARCHAR(255),
    village VARCHAR(255),
    land_area DOUBLE,
    preferred_language VARCHAR(255),
    location VARCHAR(255),
    land_size VARCHAR(255),
    soil_type VARCHAR(255),
    preferred_crops VARCHAR(255),
    INDEX idx_farmer_profile_user (user_id),
    CONSTRAINT fk_farmer_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 3. FARMS TABLE
CREATE TABLE IF NOT EXISTS farms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_name VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    area DOUBLE,
    soil_type VARCHAR(255),
    irrigation_method VARCHAR(255),
    user_id BIGINT NOT NULL,
    INDEX idx_farm_user (user_id),
    CONSTRAINT fk_farm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 4. CROPS TABLE
CREATE TABLE IF NOT EXISTS crops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop_name VARCHAR(255) NOT NULL,
    variety VARCHAR(255),
    season VARCHAR(255),
    sowing_date DATE,
    expected_harvest_date DATE,
    status VARCHAR(255),
    notes VARCHAR(1000),
    farm_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_crop_farm (farm_id),
    CONSTRAINT fk_crop_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE
);

-- 5. SOIL INFORMATION TABLE
CREATE TABLE IF NOT EXISTS soil_information (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    soil_type VARCHAR(255),
    ph DOUBLE,
    nitrogen DOUBLE,
    phosphorus DOUBLE,
    potassium DOUBLE,
    organic_matter DOUBLE,
    moisture DOUBLE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_soil_farm (farm_id),
    CONSTRAINT fk_soil_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE
);

-- 6. IRRIGATION TABLE
CREATE TABLE IF NOT EXISTS irrigation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    irrigation_type VARCHAR(255),
    frequency VARCHAR(255),
    water_source VARCHAR(255),
    last_irrigation_date DATE,
    next_irrigation_date DATE,
    notes VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_irrigation_farm (farm_id),
    CONSTRAINT fk_irrigation_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE
);

-- 7. CROP RECOMMENDATIONS TABLE
CREATE TABLE IF NOT EXISTS crop_recommendations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    soil_type VARCHAR(255),
    nitrogen DOUBLE NOT NULL,
    phosphorus DOUBLE NOT NULL,
    potassium DOUBLE NOT NULL,
    temperature DOUBLE NOT NULL,
    humidity DOUBLE NOT NULL,
    ph DOUBLE NOT NULL,
    rainfall DOUBLE NOT NULL,
    location VARCHAR(255),
    season VARCHAR(255),
    recommended_crop VARCHAR(255) NOT NULL,
    confidence_score DOUBLE,
    reason VARCHAR(1000),
    guidance VARCHAR(2000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_recommendation_user (user_id),
    CONSTRAINT fk_recommendation_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 8. CROP IMAGE ANALYSIS TABLE
CREATE TABLE IF NOT EXISTS crop_image_analysis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    image_name VARCHAR(255) NOT NULL,
    disease VARCHAR(255),
    confidence DOUBLE,
    recommendation VARCHAR(1000),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_analysis_user (user_id),
    CONSTRAINT fk_image_analysis_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 9. EXPERT QUERIES TABLE
CREATE TABLE IF NOT EXISTS expert_queries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    expert_id BIGINT,
    question VARCHAR(1000) NOT NULL,
    response VARCHAR(2000),
    status VARCHAR(255) DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_expert_query_farmer (farmer_id),
    INDEX idx_expert_query_expert (expert_id),
    INDEX idx_expert_query_status (status),
    CONSTRAINT fk_expert_query_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_expert_query_expert FOREIGN KEY (expert_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 10. KNOWLEDGE DOCUMENTS TABLE
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(255) NOT NULL,
    content LONGTEXT NOT NULL,
    source VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 11. KNOWLEDGE CHUNKS TABLE
CREATE TABLE IF NOT EXISTS knowledge_chunks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    chunk_text TEXT NOT NULL,
    chunk_index INT,
    embedding_data TEXT,
    INDEX idx_chunk_document (document_id),
    CONSTRAINT fk_chunk_document FOREIGN KEY (document_id) REFERENCES knowledge_documents(id) ON DELETE CASCADE
);

-- 12. ASSISTANT CONVERSATIONS TABLE
CREATE TABLE IF NOT EXISTS assistant_conversations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assistant_conv_user (user_id),
    CONSTRAINT fk_assistant_conversation_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 13. ASSISTANT MESSAGES TABLE
CREATE TABLE IF NOT EXISTS assistant_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    sender VARCHAR(255) NOT NULL,
    message_text LONGTEXT NOT NULL,
    sources_used VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assistant_msg_conv (conversation_id),
    CONSTRAINT fk_assistant_msg_conv FOREIGN KEY (conversation_id) REFERENCES assistant_conversations(id) ON DELETE CASCADE
);
