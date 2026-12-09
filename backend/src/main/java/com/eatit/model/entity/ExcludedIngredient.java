package com.eatit.model.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "excluded_ingredients")
@IdClass(ExcludedIngredientId.class)
public class ExcludedIngredient {
    @Id
    private UUID userId;

    @Id
    private UUID productId;

    public ExcludedIngredient() {}
    public ExcludedIngredient(UUID userId, UUID productId) {
        this.userId = userId;
        this.productId = productId;
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
}