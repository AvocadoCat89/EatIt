package com.eatit.model.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "menu_entries")
public class MenuEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID menuEntryId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "weekly_menu_id", nullable = false)
    private WeeklyMenu weeklyMenu;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(nullable = false)
    private Integer dayOfWeek; // 1 (Пн) .. 7 (Вс)

    @Column(nullable = false)
    private Integer servings = 2;

    public UUID getMenuEntryId() { return menuEntryId; }
    public void setMenuEntryId(UUID menuEntryId) { this.menuEntryId = menuEntryId; }
    public WeeklyMenu getWeeklyMenu() { return weeklyMenu; }
    public void setWeeklyMenu(WeeklyMenu weeklyMenu) { this.weeklyMenu = weeklyMenu; }
    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }
    public Integer getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(Integer dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public Integer getServings() { return servings; }
    public void setServings(Integer servings) { this.servings = servings; }
}