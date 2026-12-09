package com.eatit.model.entity;


import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "weekly_menus")
public class WeeklyMenu {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID weeklyMenuId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public UUID getWeeklyMenuId() { return weeklyMenuId; }
    public void setWeeklyMenuId(UUID weeklyMenuId) { this.weeklyMenuId = weeklyMenuId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}