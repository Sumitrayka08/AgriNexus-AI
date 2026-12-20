-- ============================================================
-- V6: Phase H - Government Schemes, MSP Records & Crop Loss Documentation
-- Additive & compatible with H2 (MODE=MySQL), MySQL 8.0, and MySQL 8.4
-- ============================================================

CREATE TABLE IF NOT EXISTS schemes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    state VARCHAR(100) NOT NULL DEFAULT 'ALL',
    district VARCHAR(100) NULL,
    crop VARCHAR(100) NULL,
    season VARCHAR(50) NULL,
    min_land_acres DOUBLE NULL,
    max_land_acres DOUBLE NULL,
    farmer_category VARCHAR(50) NULL,
    deadline_date DATE NULL,
    is_insurance BOOLEAN NOT NULL DEFAULT FALSE,
    loss_intimation_window_days INT NULL,
    official_url VARCHAR(500) NOT NULL,
    source_note VARCHAR(300) NOT NULL,
    last_verified_on DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    is_sample BOOLEAN NOT NULL DEFAULT TRUE,
    benefit_summary VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_schemes_code UNIQUE (code),
    INDEX idx_schemes_state_status (state, status),
    INDEX idx_schemes_deadline (deadline_date)
);

CREATE TABLE IF NOT EXISTS msp_prices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop VARCHAR(100) NOT NULL,
    season VARCHAR(50) NOT NULL,
    marketing_year VARCHAR(30) NOT NULL,
    price_per_quintal_inr DOUBLE NOT NULL,
    state VARCHAR(100) NOT NULL DEFAULT 'ALL',
    official_url VARCHAR(500) NOT NULL,
    source_note VARCHAR(300) NOT NULL,
    last_verified_on DATE NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_msp_crop_year (crop, marketing_year)
);

CREATE TABLE IF NOT EXISTS loss_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    public_report_id VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    farm_id BIGINT NULL,
    crop VARCHAR(100) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    event_date DATE NOT NULL,
    description VARCHAR(1500) NOT NULL,
    latitude DOUBLE NULL,
    longitude DOUBLE NULL,
    accuracy_meters DOUBLE NULL,
    captured_at_client_ist VARCHAR(64) NULL,
    server_received_ist VARCHAR(64) NOT NULL,
    finalized_at_ist VARCHAR(64) NULL,
    report_sha256 VARCHAR(64) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    photo_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_loss_reports_public_id UNIQUE (public_report_id),
    INDEX idx_loss_reports_user (user_id),
    CONSTRAINT fk_loss_reports_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_loss_reports_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS loss_photos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    loss_report_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(80) NOT NULL,
    size_bytes BIGINT NOT NULL,
    client_sha256 VARCHAR(64) NOT NULL,
    server_sha256 VARCHAR(64) NOT NULL,
    latitude DOUBLE NULL,
    longitude DOUBLE NULL,
    captured_at_ist VARCHAR(64) NULL,
    image_bytes LONGBLOB NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_loss_photos_report (loss_report_id),
    CONSTRAINT fk_loss_photos_report FOREIGN KEY (loss_report_id) REFERENCES loss_reports(id) ON DELETE CASCADE
);
