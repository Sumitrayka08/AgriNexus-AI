package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "scan_feedback")
public class ScanFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "analysis_id", nullable = false, unique = true)
    private CropImageAnalysis analysis;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "is_correct", nullable = false)
    private Boolean isCorrect;

    @Column(name = "actual_disease", length = 255)
    private String actualDisease;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ScanFeedback() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CropImageAnalysis getAnalysis() { return analysis; }
    public void setAnalysis(CropImageAnalysis analysis) { this.analysis = analysis; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Boolean getIsCorrect() { return isCorrect; }
    public void setIsCorrect(Boolean isCorrect) { this.isCorrect = isCorrect; }

    public String getActualDisease() { return actualDisease; }
    public void setActualDisease(String actualDisease) { this.actualDisease = actualDisease; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
