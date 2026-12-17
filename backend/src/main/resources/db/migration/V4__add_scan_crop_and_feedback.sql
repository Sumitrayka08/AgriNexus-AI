-- Add selected crop metadata to crop_image_analysis and store owner feedback on predictions
ALTER TABLE crop_image_analysis ADD COLUMN selected_crop VARCHAR(100) NULL;

CREATE TABLE IF NOT EXISTS scan_feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    analysis_id BIGINT NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    actual_disease VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_scan_feedback_user (user_id),
    CONSTRAINT fk_scan_feedback_analysis FOREIGN KEY (analysis_id) REFERENCES crop_image_analysis(id) ON DELETE CASCADE,
    CONSTRAINT fk_scan_feedback_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
