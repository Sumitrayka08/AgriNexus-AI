-- ============================================================
-- V5: Phase G - Farmer Low-Literacy Preference & Alert Dismissals
-- Additive & idempotent across H2 (MODE=MySQL), MySQL 8.0, and MySQL 8.4
-- ============================================================

ALTER TABLE farmer_profiles
    ADD COLUMN low_literacy_mode BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS alert_dismissals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    alert_key VARCHAR(160) NOT NULL,
    dismissed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NULL,
    INDEX idx_alert_dismissal_user (user_id),
    CONSTRAINT uk_alert_dismissal_user_key UNIQUE (user_id, alert_key),
    CONSTRAINT fk_alert_dismissal_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
