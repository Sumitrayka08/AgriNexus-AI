package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_bookings")
public class EquipmentBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private EquipmentListing equipment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "renter_id", nullable = false)
    private User renter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "pricing_mode", nullable = false, length = 20)
    private String pricingMode = "HOURLY";

    @Column(name = "hours_requested")
    private Double hoursRequested;

    @Column(name = "acres_requested")
    private Double acresRequested;

    @Column(name = "estimated_cost_inr", nullable = false)
    private Double estimatedCostInr;

    @Column(nullable = false, length = 20)
    private String status = "REQUESTED"; // REQUESTED | ACCEPTED | DECLINED | COMPLETED | CANCELLED

    private Integer rating;

    @Column(name = "rating_note", length = 300)
    private String ratingNote;

    @Column(name = "status_audit", length = 1000)
    private String statusAudit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = "REQUESTED";
        if (this.pricingMode == null) this.pricingMode = "HOURLY";
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public EquipmentListing getEquipment() { return equipment; }
    public void setEquipment(EquipmentListing equipment) { this.equipment = equipment; }
    public User getRenter() { return renter; }
    public void setRenter(User renter) { this.renter = renter; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public String getPricingMode() { return pricingMode; }
    public void setPricingMode(String pricingMode) { this.pricingMode = pricingMode; }
    public Double getHoursRequested() { return hoursRequested; }
    public void setHoursRequested(Double hoursRequested) { this.hoursRequested = hoursRequested; }
    public Double getAcresRequested() { return acresRequested; }
    public void setAcresRequested(Double acresRequested) { this.acresRequested = acresRequested; }
    public Double getEstimatedCostInr() { return estimatedCostInr; }
    public void setEstimatedCostInr(Double estimatedCostInr) { this.estimatedCostInr = estimatedCostInr; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }
    public String getRatingNote() { return ratingNote; }
    public void setRatingNote(String ratingNote) { this.ratingNote = ratingNote; }
    public String getStatusAudit() { return statusAudit; }
    public void setStatusAudit(String statusAudit) { this.statusAudit = statusAudit; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
