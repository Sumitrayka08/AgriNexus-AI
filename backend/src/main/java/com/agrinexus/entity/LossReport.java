package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "loss_reports", uniqueConstraints = @UniqueConstraint(name = "uk_loss_reports_public_id", columnNames = "public_report_id"))
public class LossReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_report_id", nullable = false, length = 64)
    private String publicReportId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_id")
    private Farm farm;

    @Column(nullable = false, length = 100)
    private String crop;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false, length = 1500)
    private String description;

    private Double latitude;
    private Double longitude;

    @Column(name = "accuracy_meters")
    private Double accuracyMeters;

    @Column(name = "captured_at_client_ist", length = 64)
    private String capturedAtClientIst;

    @Column(name = "server_received_ist", nullable = false, length = 64)
    private String serverReceivedIst;

    @Column(name = "finalized_at_ist", length = 64)
    private String finalizedAtIst;

    @Column(name = "report_sha256", length = 64)
    private String reportSha256;

    @Column(nullable = false, length = 20)
    private String status = "DRAFT"; // DRAFT | FINAL

    @Column(name = "photo_count", nullable = false)
    private Integer photoCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = "DRAFT";
        if (this.photoCount == null) this.photoCount = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPublicReportId() { return publicReportId; }
    public void setPublicReportId(String publicReportId) { this.publicReportId = publicReportId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Farm getFarm() { return farm; }
    public void setFarm(Farm farm) { this.farm = farm; }
    public String getCrop() { return crop; }
    public void setCrop(String crop) { this.crop = crop; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public Double getAccuracyMeters() { return accuracyMeters; }
    public void setAccuracyMeters(Double accuracyMeters) { this.accuracyMeters = accuracyMeters; }
    public String getCapturedAtClientIst() { return capturedAtClientIst; }
    public void setCapturedAtClientIst(String capturedAtClientIst) { this.capturedAtClientIst = capturedAtClientIst; }
    public String getServerReceivedIst() { return serverReceivedIst; }
    public void setServerReceivedIst(String serverReceivedIst) { this.serverReceivedIst = serverReceivedIst; }
    public String getFinalizedAtIst() { return finalizedAtIst; }
    public void setFinalizedAtIst(String finalizedAtIst) { this.finalizedAtIst = finalizedAtIst; }
    public String getReportSha256() { return reportSha256; }
    public void setReportSha256(String reportSha256) { this.reportSha256 = reportSha256; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getPhotoCount() { return photoCount; }
    public void setPhotoCount(Integer photoCount) { this.photoCount = photoCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
