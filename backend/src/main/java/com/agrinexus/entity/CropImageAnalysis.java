package com.agrinexus.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "crop_image_analysis")
public class CropImageAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String imageName;

    private String disease;

    private Double confidence;

    @Column(length = 1000)
    private String recommendation;

    @Column(name = "top_predictions_json", columnDefinition = "TEXT")
    private String topPredictionsJson;

    @Column(name = "low_confidence", nullable = false)
    private Boolean lowConfidence = false;

    @Column(name = "selected_crop", length = 100)
    private String selectedCrop;

    @Lob
    @Column(name = "heatmap_base64", columnDefinition = "LONGTEXT")
    private String heatmapBase64;

    private LocalDateTime createdAt;

    @Transient
    private Boolean cropFilterApplied;

    public CropImageAnalysis() {
    }

    public CropImageAnalysis(
            User user,
            String imageName,
            String disease,
            Double confidence,
            String recommendation) {

        this.user = user;
        this.imageName = imageName;
        this.disease = disease;
        this.confidence = confidence;
        this.recommendation = recommendation;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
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

    public String getTopPredictionsJson() {
        return topPredictionsJson;
    }

    public void setTopPredictionsJson(String topPredictionsJson) {
        this.topPredictionsJson = topPredictionsJson;
    }

    public Boolean getLowConfidence() {
        return lowConfidence;
    }

    public void setLowConfidence(Boolean lowConfidence) {
        this.lowConfidence = lowConfidence;
    }

    public String getSelectedCrop() {
        return selectedCrop;
    }

    public void setSelectedCrop(String selectedCrop) {
        this.selectedCrop = selectedCrop;
    }

    public String getHeatmapBase64() {
        return heatmapBase64;
    }

    public void setHeatmapBase64(String heatmapBase64) {
        this.heatmapBase64 = heatmapBase64;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getCropFilterApplied() {
        return cropFilterApplied;
    }

    public void setCropFilterApplied(Boolean cropFilterApplied) {
        this.cropFilterApplied = cropFilterApplied;
    }
}