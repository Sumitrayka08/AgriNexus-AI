package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "harvest_pool_members", uniqueConstraints = @UniqueConstraint(name = "uk_pool_member_unique", columnNames = {"pool_id", "user_id"}))
public class HarvestPoolMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pool_id", nullable = false)
    private HarvestPool pool;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "weight_kg", nullable = false)
    private Double weightKg;

    @Column(name = "estimated_share_inr", nullable = false)
    private Double estimatedShareInr;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public HarvestPool getPool() { return pool; }
    public void setPool(HarvestPool pool) { this.pool = pool; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    public Double getEstimatedShareInr() { return estimatedShareInr; }
    public void setEstimatedShareInr(Double estimatedShareInr) { this.estimatedShareInr = estimatedShareInr; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
