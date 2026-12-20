package com.agrinexus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "alert_dismissals",
        uniqueConstraints = @UniqueConstraint(name = "uk_alert_dismissal_user_key", columnNames = {"user_id", "alert_key"})
)
public class AlertDismissal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "alert_key", nullable = false, length = 160)
    private String alertKey;

    @Column(name = "dismissed_at", nullable = false)
    private LocalDateTime dismissedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    public AlertDismissal() {
    }

    public AlertDismissal(User user, String alertKey, LocalDateTime dismissedAt, LocalDateTime expiresAt) {
        this.user = user;
        this.alertKey = alertKey;
        this.dismissedAt = dismissedAt;
        this.expiresAt = expiresAt;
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

    public String getAlertKey() {
        return alertKey;
    }

    public void setAlertKey(String alertKey) {
        this.alertKey = alertKey;
    }

    public LocalDateTime getDismissedAt() {
        return dismissedAt;
    }

    public void setDismissedAt(LocalDateTime dismissedAt) {
        this.dismissedAt = dismissedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
}
