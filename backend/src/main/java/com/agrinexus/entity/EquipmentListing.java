package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_listings")
public class EquipmentListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "equipment_type", nullable = false, length = 40)
    private String equipmentType; // TRACTOR | HARVESTER | SPRAYER_DRONE | ROTAVATOR | THRESHER | OTHER

    @Column(name = "hourly_rate_inr", nullable = false)
    private Double hourlyRateInr;

    @Column(name = "crop_acre_rate_inr")
    private Double cropAcreRateInr;

    @Column(name = "operator_included", nullable = false)
    private Boolean operatorIncluded = true;

    @Column(length = 100)
    private String state;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(nullable = false, length = 120)
    private String village;

    private Double latitude;
    private Double longitude;

    @Column(name = "available_from")
    private LocalDate availableFrom;

    @Column(name = "available_to")
    private LocalDate availableTo;

    @Column(length = 800)
    private String notes;

    @Column(name = "moderation_status", nullable = false, length = 20)
    private String moderationStatus = "ACTIVE"; // ACTIVE | HIDDEN | REMOVED

    @Column(name = "rating_sum", nullable = false)
    private Integer ratingSum = 0;

    @Column(name = "rating_count", nullable = false)
    private Integer ratingCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.operatorIncluded == null) this.operatorIncluded = true;
        if (this.moderationStatus == null) this.moderationStatus = "ACTIVE";
        if (this.ratingSum == null) this.ratingSum = 0;
        if (this.ratingCount == null) this.ratingCount = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getEquipmentType() { return equipmentType; }
    public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
    public Double getHourlyRateInr() { return hourlyRateInr; }
    public void setHourlyRateInr(Double hourlyRateInr) { this.hourlyRateInr = hourlyRateInr; }
    public Double getCropAcreRateInr() { return cropAcreRateInr; }
    public void setCropAcreRateInr(Double cropAcreRateInr) { this.cropAcreRateInr = cropAcreRateInr; }
    public Boolean getOperatorIncluded() { return operatorIncluded; }
    public void setOperatorIncluded(Boolean operatorIncluded) { this.operatorIncluded = operatorIncluded; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public LocalDate getAvailableFrom() { return availableFrom; }
    public void setAvailableFrom(LocalDate availableFrom) { this.availableFrom = availableFrom; }
    public LocalDate getAvailableTo() { return availableTo; }
    public void setAvailableTo(LocalDate availableTo) { this.availableTo = availableTo; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getModerationStatus() { return moderationStatus; }
    public void setModerationStatus(String moderationStatus) { this.moderationStatus = moderationStatus; }
    public Integer getRatingSum() { return ratingSum; }
    public void setRatingSum(Integer ratingSum) { this.ratingSum = ratingSum; }
    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
