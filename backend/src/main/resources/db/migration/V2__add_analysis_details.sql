ALTER TABLE crop_image_analysis ADD COLUMN top_predictions_json TEXT NULL;
ALTER TABLE crop_image_analysis ADD COLUMN low_confidence BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE crop_image_analysis ADD COLUMN heatmap_base64 LONGTEXT NULL;
