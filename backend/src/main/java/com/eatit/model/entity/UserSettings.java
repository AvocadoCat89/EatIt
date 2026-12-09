package com.eatit.model.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "user_settings")
public class UserSettings {
    @Id
    private UUID userId;

    @Column(nullable = false)
    private Integer expiringThresholdDays = 3;

    public UserSettings() {}

    public UserSettings(UUID userId, Integer expiringThresholdDays) {
        this.userId = userId;
        this.expiringThresholdDays = expiringThresholdDays;
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public Integer getExpiringThresholdDays() { return expiringThresholdDays; }
    public void setExpiringThresholdDays(Integer expiringThresholdDays) { this.expiringThresholdDays = expiringThresholdDays; }
}