package com.eatit.model.entity;


import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "shopping_lists")
public class ShoppingList {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID shoppingListId;

    @OneToOne(optional = false)
    @JoinColumn(name = "weekly_menu_id", nullable = false, unique = true)
    private WeeklyMenu weeklyMenu;

    public UUID getShoppingListId() { return shoppingListId; }
    public void setShoppingListId(UUID shoppingListId) { this.shoppingListId = shoppingListId; }
    public WeeklyMenu getWeeklyMenu() { return weeklyMenu; }
    public void setWeeklyMenu(WeeklyMenu weeklyMenu) { this.weeklyMenu = weeklyMenu; }
}