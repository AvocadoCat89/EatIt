package com.eatit.model.enums;

public enum CookingMethod {
    BOIL("Варка"),
    FRY("Жарка"),
    BAKE("Запекание"),
    STEW("Тушение"),
    RAW("Без термообработки");

    private final String label;

    CookingMethod(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}