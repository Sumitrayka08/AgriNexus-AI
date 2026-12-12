-- ============================================================
-- AGRINEXUS AI DATABASE SCHEMA (agrinexus_db)
-- Note: spring.jpa.hibernate.ddl-auto=update is for local development only.
-- For production deployments, manage schema evolution via versioned
-- Flyway migrations paired with spring.jpa.hibernate.ddl-auto=validate.
-- ============================================================

CREATE DATABASE IF NOT EXISTS agrinexus_db;
USE agrinexus_db;

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    phone VARCHAR(50),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_email (email),
    INDEX idx_user_role (role)
);

-- 2. FARMER PROFILES TABLE
CREATE TABLE IF NOT EXISTS farmer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    phone VARCHAR(50),
    address VARCHAR(255),
    state VARCHAR(100),
    district VARCHAR(100),
    village VARCHAR(100),
    land_area DOUBLE,
    preferred_language VARCHAR(50),
    location VARCHAR(255),
    land_size VARCHAR(100),
    soil_type VARCHAR(100),
    preferred_crops VARCHAR(255),
    CONSTRAINT fk_farmer_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_farmer_profile_user (user_id)
);

-- 3. FARMS TABLE
CREATE TABLE IF NOT EXISTS farms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_name VARCHAR(255) NOT NULL,
    location VARCHAR(255),
    area DOUBLE,
    soil_type VARCHAR(100),
    irrigation_method VARCHAR(100),
    user_id BIGINT NOT NULL,
    CONSTRAINT fk_farm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_farm_user (user_id)
);

-- 4. CROPS TABLE
CREATE TABLE IF NOT EXISTS crops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop_name VARCHAR(255) NOT NULL,
    variety VARCHAR(100),
    season VARCHAR(100),
    sowing_date DATE,
    expected_harvest_date DATE,
    status VARCHAR(50),
    notes VARCHAR(1000),
    farm_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_crop_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE,
    INDEX idx_crop_farm (farm_id)
);

-- 5. SOIL INFORMATION TABLE
CREATE TABLE IF NOT EXISTS soil_information (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    soil_type VARCHAR(100),
    ph DOUBLE,
    nitrogen DOUBLE,
    phosphorus DOUBLE,
    potassium DOUBLE,
    organic_matter DOUBLE,
    moisture DOUBLE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_soil_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE,
    INDEX idx_soil_farm (farm_id)
);

-- 6. IRRIGATION TABLE
CREATE TABLE IF NOT EXISTS irrigation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farm_id BIGINT NOT NULL,
    irrigation_type VARCHAR(100),
    frequency VARCHAR(100),
    water_source VARCHAR(100),
    last_irrigation_date DATE,
    next_irrigation_date DATE,
    notes TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_irrigation_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE,
    INDEX idx_irrigation_farm (farm_id)
);

-- 7. CROP RECOMMENDATIONS TABLE
CREATE TABLE IF NOT EXISTS crop_recommendations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    soil_type VARCHAR(100),
    nitrogen DOUBLE NOT NULL,
    phosphorus DOUBLE NOT NULL,
    potassium DOUBLE NOT NULL,
    temperature DOUBLE NOT NULL,
    humidity DOUBLE NOT NULL,
    ph DOUBLE NOT NULL,
    rainfall DOUBLE NOT NULL,
    location VARCHAR(255),
    season VARCHAR(100),
    recommended_crop VARCHAR(255) NOT NULL,
    confidence_score DOUBLE,
    reason VARCHAR(1000),
    guidance VARCHAR(2000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_recommendation_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_recommendation_user (user_id)
);

-- 8. CROP IMAGE ANALYSIS TABLE
CREATE TABLE IF NOT EXISTS crop_image_analysis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    image_name VARCHAR(255) NOT NULL,
    disease VARCHAR(255),
    confidence DOUBLE,
    recommendation TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_image_analysis_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_analysis_user (user_id)
);

-- 9. EXPERT QUERIES TABLE
CREATE TABLE IF NOT EXISTS expert_queries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    expert_id BIGINT,
    question VARCHAR(1000) NOT NULL,
    response VARCHAR(2000),
    status VARCHAR(50) DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_expert_query_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_expert_query_expert FOREIGN KEY (expert_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_expert_query_farmer (farmer_id),
    INDEX idx_expert_query_expert (expert_id),
    INDEX idx_expert_query_status (status)
);

-- 10. KNOWLEDGE DOCUMENTS TABLE
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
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
    CONSTRAINT fk_chunk_document FOREIGN KEY (document_id) REFERENCES knowledge_documents(id) ON DELETE CASCADE,
    INDEX idx_chunk_document (document_id)
);

-- 12. ASSISTANT CONVERSATIONS TABLE
CREATE TABLE IF NOT EXISTS assistant_conversations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assistant_conversation_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_assistant_conv_user (user_id)
);

-- 13. ASSISTANT MESSAGES TABLE
CREATE TABLE IF NOT EXISTS assistant_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    sender VARCHAR(50) NOT NULL,
    message_text LONGTEXT NOT NULL,
    sources_used VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assistant_msg_conv FOREIGN KEY (conversation_id) REFERENCES assistant_conversations(id) ON DELETE CASCADE,
    INDEX idx_assistant_msg_conv (conversation_id)
);
