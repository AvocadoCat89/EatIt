package com.eatit.app.network;

import com.eatit.app.model.Models.*;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;

public interface EatItApi {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest req);

    @GET("products")
    Call<List<ProductDto>> getProducts();

    @GET("fridge")
    Call<List<FridgeItemDto>> getFridge(@Header("X-User-Id") String userId);

    @POST("fridge")
    Call<FridgeItemDto> addFridgeItem(@Header("X-User-Id") String userId, @Body AddFridgeItemRequest req);

    @PUT("fridge/{id}")
    Call<FridgeItemDto> updateFridgeQty(@Header("X-User-Id") String userId, @Path("id") String id, @Body UpdateFridgeQuantityRequest req);

    @DELETE("fridge/{id}")
    Call<Void> deleteFridgeItem(@Header("X-User-Id") String userId, @Path("id") String id);

    @GET("recipes/match")
    Call<List<RecipeDto>> matchRecipes(
            @Header("X-User-Id") String userId,
            @Query("query") String query,
            @Query("cookingMethod") String cookingMethod,
            @Query("maxTimeMin") Integer maxTimeMin,
            @Query("prioritizeExpiring") boolean prioritizeExpiring,
            @Query("includeExpired") boolean includeExpired
    );

    @POST("recipes/{id}/start-cooking")
    Call<StartCookingResponse> startCooking(@Header("X-User-Id") String userId, @Path("id") String recipeId, @Body StartCookingRequest req);

    @GET("settings")
    Call<SettingsDto> getSettings(@Header("X-User-Id") String userId);

    @PUT("settings")
    Call<SettingsDto> updateSettings(@Header("X-User-Id") String userId, @Body SettingsDto req);

    @GET("excluded")
    Call<List<ProductDto>> getExcluded(@Header("X-User-Id") String userId);

    @POST("excluded/{productId}")
    Call<Void> addExcluded(@Header("X-User-Id") String userId, @Path("productId") String productId);

    @DELETE("excluded/{productId}")
    Call<Void> removeExcluded(@Header("X-User-Id") String userId, @Path("productId") String productId);

    @GET("menu")
    Call<List<MenuEntryDto>> getMenu(@Header("X-User-Id") String userId);

    @POST("menu/entries")
    Call<MenuEntryDto> addMenuEntry(@Header("X-User-Id") String userId, @Body AddMenuEntryRequest req);

    @DELETE("menu/entries/{id}")
    Call<Void> deleteMenuEntry(@Header("X-User-Id") String userId, @Path("id") String id);

    @POST("menu/shopping-list/generate")
    Call<List<ShoppingItemDto>> generateShoppingList(@Header("X-User-Id") String userId);

    @GET("menu/shopping-list")
    Call<List<ShoppingItemDto>> getShoppingList(@Header("X-User-Id") String userId);

    @PATCH("menu/shopping-list/items/{id}/toggle")
    Call<ShoppingItemDto> toggleShoppingItem(@Header("X-User-Id") String userId, @Path("id") String itemId);

    @POST("admin/recipes")
    Call<RecipeDto> createRecipe(@Header("X-User-Id") String adminId, @Body CreateRecipeRequest req);

    @GET("admin/metrics")
    Call<MetricsDto> getMetrics();

    @POST("logs/error")
    Call<Void> logError(@Header("X-User-Id") String userId, @Body ErrorLogRequest req);
}