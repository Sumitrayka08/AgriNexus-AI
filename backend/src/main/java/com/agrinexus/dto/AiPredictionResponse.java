package com.agrinexus.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class AiPredictionResponse {

    private String disease;
    private Double confidence;
    private String recommendation;

    @JsonProperty("top_predictions")
    private List<TopPrediction> topPredictions;

    @JsonProperty("low_confidence")
    private Boolean lowConfidence;

    @JsonProperty("confidence_threshold")
    private Double confidenceThreshold;

    @JsonProperty("heatmap_base64")
    private String heatmapBase64;

    public AiPredictionResponse() {
    }

    public String getDisease() {
        return disease;
    }

    public void setDisease(String disease) {
        this.disease = disease;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public List<TopPrediction> getTopPredictions() {
        return topPredictions;
    }

    public void setTopPredictions(List<TopPrediction> topPredictions) {
        this.topPredictions = topPredictions;
    }

    public Boolean getLowConfidence() {
        return lowConfidence;
    }

    public void setLowConfidence(Boolean lowConfidence) {
        this.lowConfidence = lowConfidence;
    }

    public Double getConfidenceThreshold() {
        return confidenceThreshold;
    }

    public void setConfidenceThreshold(Double confidenceThreshold) {
        this.confidenceThreshold = confidenceThreshold;
    }

    public String getHeatmapBase64() {
        return heatmapBase64;
    }

    public void setHeatmapBase64(String heatmapBase64) {
        this.heatmapBase64 = heatmapBase64;
    }

    public static class TopPrediction {
        private String disease;
        private Double confidence;
        private String recommendation;

        public TopPrediction() {
        }

        public TopPrediction(String disease, Double confidence, String recommendation) {
            this.disease = disease;
            this.confidence = confidence;
            this.recommendation = recommendation;
        }

        public String getDisease() {
            return disease;
        }

        public void setDisease(String disease) {
            this.disease = disease;
        }

        public Double getConfidence() {
            return confidence;
        }

        public void setConfidence(Double confidence) {
            this.confidence = confidence;
        }

        public String getRecommendation() {
            return recommendation;
        }

        public void setRecommendation(String recommendation) {
            this.recommendation = recommendation;
        }
    }
}
