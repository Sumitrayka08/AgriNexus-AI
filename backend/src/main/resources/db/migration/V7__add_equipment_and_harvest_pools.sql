-- ============================================================
-- V7: Phase I - Equipment Marketplace, Bookings, Moderation & Harvest Pooling
-- Additive & compatible with H2 (MODE=MySQL), MySQL 8.0, and MySQL 8.4
-- ============================================================

CREATE TABLE IF NOT EXISTS marketplace_bans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    banned_by_id BIGINT NULL,
    banned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_marketplace_bans_user UNIQUE (user_id),
    CONSTRAINT fk_marketplace_bans_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_marketplace_bans_admin FOREIGN KEY (banned_by_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS equipment_listings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    equipment_type VARCHAR(40) NOT NULL,
    hourly_rate_inr DOUBLE NOT NULL,
    crop_acre_rate_inr DOUBLE NULL,
    operator_included BOOLEAN NOT NULL DEFAULT TRUE,
    state VARCHAR(100) NULL,
    district VARCHAR(100) NOT NULL,
    village VARCHAR(120) NOT NULL,
    latitude DOUBLE NULL,
    longitude DOUBLE NULL,
    available_from DATE NULL,
    available_to DATE NULL,
    notes VARCHAR(800) NULL,
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    rating_sum INT NOT NULL DEFAULT 0,
    rating_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_equipment_owner (owner_id),
    INDEX idx_equipment_district_type (district, equipment_type, moderation_status),
    CONSTRAINT fk_equipment_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS equipment_bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    equipment_id BIGINT NOT NULL,
    renter_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    pricing_mode VARCHAR(20) NOT NULL DEFAULT 'HOURLY',
    hours_requested DOUBLE NULL,
    acres_requested DOUBLE NULL,
    estimated_cost_inr DOUBLE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    rating INT NULL,
    rating_note VARCHAR(300) NULL,
    status_audit VARCHAR(1000) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_booking_equipment_status (equipment_id, status, start_time, end_time),
    INDEX idx_booking_renter (renter_id),
    INDEX idx_booking_owner (owner_id),
    CONSTRAINT fk_booking_equipment FOREIGN KEY (equipment_id) REFERENCES equipment_listings(id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_renter FOREIGN KEY (renter_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS equipment_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    equipment_id BIGINT NOT NULL,
    reporter_id BIGINT NOT NULL,
    reason VARCHAR(600) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    admin_note VARCHAR(500) NULL,
    actioned_by_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_equipment_reports_status (status),
    CONSTRAINT fk_eq_report_equipment FOREIGN KEY (equipment_id) REFERENCES equipment_listings(id) ON DELETE CASCADE,
    CONSTRAINT fk_eq_report_reporter FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_eq_report_admin FOREIGN KEY (actioned_by_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS harvest_pools (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    creator_id BIGINT NOT NULL,
    crop VARCHAR(100) NOT NULL,
    market_name VARCHAR(150) NOT NULL,
    district VARCHAR(100) NOT NULL,
    village VARCHAR(120) NOT NULL,
    dispatch_date DATE NOT NULL,
    vehicle_type VARCHAR(80) NOT NULL,
    truck_capacity_kg DOUBLE NOT NULL,
    total_transport_cost_inr DOUBLE NOT NULL,
    committed_weight_kg DOUBLE NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes VARCHAR(600) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_pool_district_date (district, dispatch_date, status),
    CONSTRAINT fk_pool_creator FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS harvest_pool_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pool_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    weight_kg DOUBLE NOT NULL,
    estimated_share_inr DOUBLE NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_pool_member_unique UNIQUE (pool_id, user_id),
    INDEX idx_pool_member_user (user_id),
    CONSTRAINT fk_pool_member_pool FOREIGN KEY (pool_id) REFERENCES harvest_pools(id) ON DELETE CASCADE,
    CONSTRAINT fk_pool_member_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
