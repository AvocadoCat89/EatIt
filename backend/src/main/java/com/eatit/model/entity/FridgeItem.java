package com.eatit.model.entity;

import com.eatit.model.enums.ExpirySource;
import com.eatit.model.enums.Unit;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "fridge_items")
public class FridgeItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID fridgeItemId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExpirySource expirySource;

    @Column(nullable = false)
    private boolean isExpiring = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getFridgeItemId() { return fridgeItemId; }
    public void setFridgeItemId(UUID fridgeItemId) { this.fridgeItemId = fridgeItemId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public Unit getUnit() { return unit; }
    public void setUnit(Unit unit) { this.unit = unit; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public ExpirySource getExpirySource() { return expirySource; }
    public void setExpirySource(ExpirySource expirySource) { this.expirySource = expirySource; }
    public boolean isExpiring() { return isExpiring; }
    public void setExpiring(boolean expiring) { isExpiring = expiring; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}