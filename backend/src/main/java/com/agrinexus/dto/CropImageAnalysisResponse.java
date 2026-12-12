package com.agrinexus.dto;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class CropImageAnalysisResponse {

    private Long id;
    private String imageName;
    private String disease;
    private Double confidence;
    private String recommendation;
    private List<AiPredictionResponse.TopPrediction> topPredictions = Collections.emptyList();
    private Boolean lowConfidence;
    private String heatmapBase64;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getImageName() { return imageName; }
    public void setImageName(String imageName) { this.imageName = imageName; }

    public String getDisease() { return disease; }
    public void setDisease(String disease) { this.disease = disease; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public List<AiPredictionResponse.TopPrediction> getTopPredictions() { return topPredictions; }
    public void setTopPredictions(List<AiPredictionResponse.TopPrediction> topPredictions) { this.topPredictions = topPredictions; }

    public Boolean getLowConfidence() { return lowConfidence; }
    public void setLowConfidence(Boolean lowConfidence) { this.lowConfidence = lowConfidence; }

    public String getHeatmapBase64() { return heatmapBase64; }
    public void setHeatmapBase64(String heatmapBase64) { this.heatmapBase64 = heatmapBase64; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
