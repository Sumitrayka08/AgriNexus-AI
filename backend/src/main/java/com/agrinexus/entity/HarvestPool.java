package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "harvest_pools")
public class HarvestPool {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @Column(nullable = false, length = 100)
    private String crop;

    @Column(name = "market_name", nullable = false, length = 150)
    private String marketName;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(nullable = false, length = 120)
    private String village;

    @Column(name = "dispatch_date", nullable = false)
    private LocalDate dispatchDate;

    @Column(name = "vehicle_type", nullable = false, length = 80)
    private String vehicleType;

    @Column(name = "truck_capacity_kg", nullable = false)
    private Double truckCapacityKg;

    @Column(name = "total_transport_cost_inr", nullable = false)
    private Double totalTransportCostInr;

    @Column(name = "committed_weight_kg", nullable = false)
    private Double committedWeightKg = 0.0;

    @Column(nullable = false, length = 20)
    private String status = "OPEN"; // OPEN | MATCHED | DISPATCHED | CANCELLED

    @Column(length = 600)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.committedWeightKg == null) this.committedWeightKg = 0.0;
        if (this.status == null) this.status = "OPEN";
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getCreator() { return creator; }
    public void setCreator(User creator) { this.creator = creator; }
    public String getCrop() { return crop; }
    public void setCrop(String crop) { this.crop = crop; }
    public String getMarketName() { return marketName; }
    public void setMarketName(String marketName) { this.marketName = marketName; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public LocalDate getDispatchDate() { return dispatchDate; }
    public void setDispatchDate(LocalDate dispatchDate) { this.dispatchDate = dispatchDate; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public Double getTruckCapacityKg() { return truckCapacityKg; }
    public void setTruckCapacityKg(Double truckCapacityKg) { this.truckCapacityKg = truckCapacityKg; }
    public Double getTotalTransportCostInr() { return totalTransportCostInr; }
    public void setTotalTransportCostInr(Double totalTransportCostInr) { this.totalTransportCostInr = totalTransportCostInr; }
    public Double getCommittedWeightKg() { return committedWeightKg; }
    public void setCommittedWeightKg(Double committedWeightKg) { this.committedWeightKg = committedWeightKg; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
