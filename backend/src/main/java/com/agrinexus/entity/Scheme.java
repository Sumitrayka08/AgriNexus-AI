package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "schemes", uniqueConstraints = @UniqueConstraint(name = "uk_schemes_code", columnNames = "code"))
public class Scheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 100)
    private String state = "ALL";

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String crop;

    @Column(length = 50)
    private String season;

    @Column(name = "min_land_acres")
    private Double minLandAcres;

    @Column(name = "max_land_acres")
    private Double maxLandAcres;

    @Column(name = "farmer_category", length = 50)
    private String farmerCategory;

    @Column(name = "deadline_date")
    private LocalDate deadlineDate;

    @Column(name = "is_insurance", nullable = false)
    private Boolean isInsurance = false;

    @Column(name = "loss_intimation_window_days")
    private Integer lossIntimationWindowDays;

    @Column(name = "official_url", nullable = false, length = 500)
    private String officialUrl;

    @Column(name = "source_note", nullable = false, length = 300)
    private String sourceNote;

    @Column(name = "last_verified_on")
    private LocalDate lastVerifiedOn;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE"; // ACTIVE | EXPIRED | RETIRED

    @Column(name = "is_sample", nullable = false)
    private Boolean isSample = true;

    @Column(name = "benefit_summary", nullable = false, length = 1000)
    private String benefitSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.state == null || this.state.isBlank()) this.state = "ALL";
        if (this.status == null || this.status.isBlank()) this.status = "ACTIVE";
        if (this.isInsurance == null) this.isInsurance = false;
        if (this.isSample == null) this.isSample = true;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getCrop() { return crop; }
    public void setCrop(String crop) { this.crop = crop; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public Double getMinLandAcres() { return minLandAcres; }
    public void setMinLandAcres(Double minLandAcres) { this.minLandAcres = minLandAcres; }
    public Double getMaxLandAcres() { return maxLandAcres; }
    public void setMaxLandAcres(Double maxLandAcres) { this.maxLandAcres = maxLandAcres; }
    public String getFarmerCategory() { return farmerCategory; }
    public void setFarmerCategory(String farmerCategory) { this.farmerCategory = farmerCategory; }
    public LocalDate getDeadlineDate() { return deadlineDate; }
    public void setDeadlineDate(LocalDate deadlineDate) { this.deadlineDate = deadlineDate; }
    public Boolean getIsInsurance() { return isInsurance; }
    public void setIsInsurance(Boolean isInsurance) { this.isInsurance = isInsurance; }
    public Integer getLossIntimationWindowDays() { return lossIntimationWindowDays; }
    public void setLossIntimationWindowDays(Integer lossIntimationWindowDays) { this.lossIntimationWindowDays = lossIntimationWindowDays; }
    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
    public String getSourceNote() { return sourceNote; }
    public void setSourceNote(String sourceNote) { this.sourceNote = sourceNote; }
    public LocalDate getLastVerifiedOn() { return lastVerifiedOn; }
    public void setLastVerifiedOn(LocalDate lastVerifiedOn) { this.lastVerifiedOn = lastVerifiedOn; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getIsSample() { return isSample; }
    public void setIsSample(Boolean isSample) { this.isSample = isSample; }
    public String getBenefitSummary() { return benefitSummary; }
    public void setBenefitSummary(String benefitSummary) { this.benefitSummary = benefitSummary; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
