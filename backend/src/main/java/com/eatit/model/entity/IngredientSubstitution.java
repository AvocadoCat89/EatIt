package com.eatit.model.entity;


import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "ingredient_substitutions")
public class IngredientSubstitution {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID substitutionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_ingredient_id", nullable = false)
    private RecipeIngredient recipeIngredient;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    public UUID getSubstitutionId() { return substitutionId; }
    public void setSubstitutionId(UUID substitutionId) { this.substitutionId = substitutionId; }
    public RecipeIngredient getRecipeIngredient() { return recipeIngredient; }
    public void setRecipeIngredient(RecipeIngredient recipeIngredient) { this.recipeIngredient = recipeIngredient; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
}