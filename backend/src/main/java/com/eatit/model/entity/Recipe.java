package com.eatit.model.entity;


import com.eatit.model.enums.CookingMethod;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "recipes")
public class Recipe {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID recipeId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private Integer cookTimeMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CookingMethod cookingMethod;

    @Column(nullable = false)
    private Integer baseServings = 2;

    @Column(nullable = false, length = 4000)
    private String instructions;

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeIngredient> ingredients = new ArrayList<>();

    public UUID getRecipeId() { return recipeId; }
    public void setRecipeId(UUID recipeId) { this.recipeId = recipeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Integer getCookTimeMin() { return cookTimeMin; }
    public void setCookTimeMin(Integer cookTimeMin) { this.cookTimeMin = cookTimeMin; }
    public CookingMethod getCookingMethod() { return cookingMethod; }
    public void setCookingMethod(CookingMethod cookingMethod) { this.cookingMethod = cookingMethod; }
    public Integer getBaseServings() { return baseServings; }
    public void setBaseServings(Integer baseServings) { this.baseServings = baseServings; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public List<RecipeIngredient> getIngredients() { return ingredients; }
    public void setIngredients(List<RecipeIngredient> ingredients) { this.ingredients = ingredients; }
}