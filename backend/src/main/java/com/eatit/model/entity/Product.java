package com.eatit.model.entity;

import com.eatit.model.enums.Unit;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID productId;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private Integer defaultShelfLifeDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit defaultUnit;

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getDefaultShelfLifeDays() { return defaultShelfLifeDays; }
    public void setDefaultShelfLifeDays(Integer defaultShelfLifeDays) { this.defaultShelfLifeDays = defaultShelfLifeDays; }
    public Unit getDefaultUnit() { return defaultUnit; }
    public void setDefaultUnit(Unit defaultUnit) { this.defaultUnit = defaultUnit; }
}