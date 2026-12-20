package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "msp_prices")
public class MspPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String crop;

    @Column(nullable = false, length = 50)
    private String season;

    @Column(name = "marketing_year", nullable = false, length = 30)
    private String marketingYear;

    @Column(name = "price_per_quintal_inr", nullable = false)
    private Double pricePerQuintalInr;

    @Column(nullable = false, length = 100)
    private String state = "ALL";

    @Column(name = "official_url", nullable = false, length = 500)
    private String officialUrl;

    @Column(name = "source_note", nullable = false, length = 300)
    private String sourceNote;

    @Column(name = "last_verified_on")
    private LocalDate lastVerifiedOn;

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
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCrop() { return crop; }
    public void setCrop(String crop) { this.crop = crop; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public String getMarketingYear() { return marketingYear; }
    public void setMarketingYear(String marketingYear) { this.marketingYear = marketingYear; }
    public Double getPricePerQuintalInr() { return pricePerQuintalInr; }
    public void setPricePerQuintalInr(Double pricePerQuintalInr) { this.pricePerQuintalInr = pricePerQuintalInr; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
    public String getSourceNote() { return sourceNote; }
    public void setSourceNote(String sourceNote) { this.sourceNote = sourceNote; }
    public LocalDate getLastVerifiedOn() { return lastVerifiedOn; }
    public void setLastVerifiedOn(LocalDate lastVerifiedOn) { this.lastVerifiedOn = lastVerifiedOn; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
