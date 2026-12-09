package com.eatit.dto;

import com.eatit.model.entity.AppEventLog;
import com.eatit.model.enums.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class EatItDtos {

    public record LoginRequest(String username, String password) {}

    public record LoginResponse(UUID userId, String username, Role role, Integer expiringThresholdDays) {}

    public record ProductDto(UUID productId, String name, Integer defaultShelfLifeDays, Unit defaultUnit, String unitLabel) {}

    public record AddFridgeItemRequest(UUID productId, String customProductName, BigDecimal quantity, Unit unit, LocalDate expiryDate) {}

    public record UpdateFridgeQuantityRequest(BigDecimal quantity) {}

    public record FridgeItemDto(
            UUID fridgeItemId,
            UUID productId,
            String productName,
            BigDecimal quantity,
            Unit unit,
            String unitLabel,
            LocalDate expiryDate,
            ExpirySource expirySource,
            boolean isExpiring,
            boolean isExpired,
            long daysLeft,
            boolean expiryAutoFilled
    ) {}

    public record RecipeIngredientDto(
            UUID productId,
            String productName,
            BigDecimal quantity,
            Unit unit,
            String unitLabel,
            boolean inFridge,
            boolean isExpiring,
            List<String> substitutions,
            String usedSubstitution
    ) {}

    public record RecipeDto(
            UUID recipeId,
            String title,
            Integer cookTimeMin,
            CookingMethod cookingMethod,
            String cookingMethodLabel,
            Integer baseServings,
            String instructions,
            int expiringMatchedCount,
            int matchedCount,
            int totalIngredients,
            List<String> priorityNotes,
            List<RecipeIngredientDto> ingredients
    ) {}

    public record StartCookingRequest(Integer servings, boolean deductFromFridge) {}

    public record StartCookingResponse(String message, int deductedCount) {}

    public record SettingsDto(Integer expiringThresholdDays) {}

    public record AddMenuEntryRequest(UUID recipeId, Integer dayOfWeek, Integer servings) {}

    public record MenuEntryDto(UUID menuEntryId, Integer dayOfWeek, UUID recipeId, String recipeTitle, Integer cookTimeMin, Integer servings) {}

    public record ShoppingItemDto(UUID shoppingItemId, UUID productId, String productName, BigDecimal quantity, Unit unit, String unitLabel, boolean isChecked) {}

    public record CreateIngredientReq(UUID productId, BigDecimal quantity, Unit unit, List<UUID> substitutionProductIds) {}

    public record CreateRecipeRequest(String title, Integer cookTimeMin, CookingMethod cookingMethod, Integer baseServings, String instructions, List<CreateIngredientReq> ingredients) {}

    public record CreateProductRequest(String name, Integer defaultShelfLifeDays, Unit defaultUnit) {}

    public record ErrorLogRequest(EventType eventType, String message) {}

    public record MetricsDto(
            long startCookingCount,
            long shoppingListsCreated,
            long shoppingItemsChecked,
            long totalShoppingItems,
            double shoppingCompletionPercent,
            long errorCount,
            List<AppEventLog> recentLogs
    ) {}
}