package com.eatit.model.enums;

import java.math.BigDecimal;

public enum Unit {
    G("г", "MASS", BigDecimal.ONE),
    KG("кг", "MASS", new BigDecimal("1000")),
    ML("мл", "VOLUME", BigDecimal.ONE),
    L("л", "VOLUME", new BigDecimal("1000")),
    PCS("шт", "COUNT", BigDecimal.ONE);

    private final String label;
    private final String dimension;
    private final BigDecimal factorToBase;

    Unit(String label, String dimension, BigDecimal factorToBase) {
        this.label = label;
        this.dimension = dimension;
        this.factorToBase = factorToBase;
    }

    public String getLabel() { return label; }
    public String getDimension() { return dimension; }
    public BigDecimal getFactorToBase() { return factorToBase; }

    public BigDecimal toBase(BigDecimal value) {
        return value.multiply(factorToBase);
    }

    public boolean isCompatibleWith(Unit other) {
        return this.dimension.equals(other.dimension);
    }

    public Unit getBaseUnit() {
        return switch (dimension) {
            case "MASS" -> G;
            case "VOLUME" -> ML;
            default -> PCS;
        };
    }
}