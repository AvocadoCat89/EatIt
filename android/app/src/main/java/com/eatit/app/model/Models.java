package com.eatit.app.model;

import java.util.List;

public class Models {

    public static class LoginRequest {
        public String username;
        public String password;
        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    public static class LoginResponse {
        public String userId;
        public String username;
        public String role; // USER | ADMIN
        public int expiringThresholdDays;
    }

    public static class ProductDto {
        public String productId;
        public String name;
        public int defaultShelfLifeDays;
        public String defaultUnit;
        public String unitLabel;

        @Override
        public String toString() {
            return name + " (" + unitLabel + ")";
        }
    }

    public static class AddFridgeItemRequest {
        public String productId;
        public String customProductName;
        public double quantity;
        public String unit;
        public String expiryDate; // yyyy-MM-dd или null

        public AddFridgeItemRequest(String productId, String customProductName, double quantity, String unit, String expiryDate) {
            this.productId = productId;
            this.customProductName = customProductName;
            this.quantity = quantity;
            this.unit = unit;
            this.expiryDate = expiryDate;
        }
    }

    public static class UpdateFridgeQuantityRequest {
        public double quantity;
        public UpdateFridgeQuantityRequest(double quantity) { this.quantity = quantity; }
    }

    public static class FridgeItemDto {
        public String fridgeItemId;
        public String productId;
        public String productName;
        public double quantity;
        public String unit;
        public String unitLabel;
        public String expiryDate; // yyyy-MM-dd
        public String expirySource;
        public boolean isExpiring;
        public boolean isExpired;
        public long daysLeft;
        public boolean expiryAutoFilled;
    }

    public static class RecipeIngredientDto {
        public String productId;
        public String productName;
        public double quantity;
        public String unit;
        public String unitLabel;
        public boolean inFridge;
        public boolean isExpiring;
        public List<String> substitutions;
        public String usedSubstitution;
    }

    public static class RecipeDto {
        public String recipeId;
        public String title;
        public int cookTimeMin;
        public String cookingMethod;
        public String cookingMethodLabel;
        public int baseServings;
        public String instructions;
        public int expiringMatchedCount;
        public int matchedCount;
        public int totalIngredients;
        public List<String> priorityNotes;
        public List<RecipeIngredientDto> ingredients;
    }

    public static class StartCookingRequest {
        public int servings;
        public boolean deductFromFridge;
        public StartCookingRequest(int servings, boolean deductFromFridge) {
            this.servings = servings;
            this.deductFromFridge = deductFromFridge;
        }
    }

    public static class StartCookingResponse {
        public String message;
        public int deductedCount;
    }

    public static class SettingsDto {
        public int expiringThresholdDays;
        public SettingsDto(int expiringThresholdDays) { this.expiringThresholdDays = expiringThresholdDays; }
    }

    public static class AddMenuEntryRequest {
        public String recipeId;
        public int dayOfWeek;
        public int servings;
        public AddMenuEntryRequest(String recipeId, int dayOfWeek, int servings) {
            this.recipeId = recipeId;
            this.dayOfWeek = dayOfWeek;
            this.servings = servings;
        }
    }

    public static class MenuEntryDto {
        public String menuEntryId;
        public int dayOfWeek;
        public String recipeId;
        public String recipeTitle;
        public int cookTimeMin;
        public int servings;
    }

    public static class ShoppingItemDto {
        public String shoppingItemId;
        public String productId;
        public String productName;
        public double quantity;
        public String unit;
        public String unitLabel;
        public boolean isChecked;
    }

    public static class CreateIngredientReq {
        public String productId;
        public double quantity;
        public String unit;
        public List<String> substitutionProductIds;
        public CreateIngredientReq(String productId, double quantity, String unit, List<String> substitutionProductIds) {
            this.productId = productId;
            this.quantity = quantity;
            this.unit = unit;
            this.substitutionProductIds = substitutionProductIds;
        }
    }

    public static class CreateRecipeRequest {
        public String title;
        public int cookTimeMin;
        public String cookingMethod;
        public int baseServings;
        public String instructions;
        public List<CreateIngredientReq> ingredients;
        public CreateRecipeRequest(String title, int cookTimeMin, String cookingMethod, int baseServings, String instructions, List<CreateIngredientReq> ingredients) {
            this.title = title;
            this.cookTimeMin = cookTimeMin;
            this.cookingMethod = cookingMethod;
            this.baseServings = baseServings;
            this.instructions = instructions;
            this.ingredients = ingredients;
        }
    }

    public static class MetricsDto {
        public long startCookingCount;
        public long shoppingListsCreated;
        public long shoppingItemsChecked;
        public long totalShoppingItems;
        public double shoppingCompletionPercent;
        public long errorCount;
    }

    public static class ErrorLogRequest {
        public String eventType;
        public String message;
        public ErrorLogRequest(String eventType, String message) {
            this.eventType = eventType;
            this.message = message;
        }
    }
}