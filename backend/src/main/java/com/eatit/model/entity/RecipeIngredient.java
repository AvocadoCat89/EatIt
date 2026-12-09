package com.eatit.model.entity;

import com.eatit.model.enums.Unit;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "recipe_ingredients")
public class RecipeIngredient {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID recipeIngredientId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @OneToMany(mappedBy = "recipeIngredient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<IngredientSubstitution> substitutions = new ArrayList<>();

    public UUID getRecipeIngredientId() { return recipeIngredientId; }
    public void setRecipeIngredientId(UUID recipeIngredientId) { this.recipeIngredientId = recipeIngredientId; }
    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public Unit getUnit() { return unit; }
    public void setUnit(Unit unit) { this.unit = unit; }
    public List<IngredientSubstitution> getSubstitutions() { return substitutions; }
    public void setSubstitutions(List<IngredientSubstitution> substitutions) { this.substitutions = substitutions; }
}