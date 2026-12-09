package com.eatit.service;


import com.eatit.dto.EatItDtos.*;
import com.eatit.model.entity.*;
import com.eatit.model.enums.CookingMethod;
import com.eatit.model.enums.EventType;
import com.eatit.model.enums.Role;
import com.eatit.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional
public class RecipeService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final RecipeRepository recipeRepo;
    private final FridgeItemRepository fridgeRepo;
    private final ExcludedIngredientRepository excludedRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final UserSettingsRepository settingsRepo;
    private final AppEventLogRepository logRepo;

    public RecipeService(RecipeRepository recipeRepo, FridgeItemRepository fridgeRepo,
                         ExcludedIngredientRepository excludedRepo, ProductRepository productRepo,
                         UserRepository userRepo, UserSettingsRepository settingsRepo,
                         AppEventLogRepository logRepo) {
        this.recipeRepo = recipeRepo;
        this.fridgeRepo = fridgeRepo;
        this.excludedRepo = excludedRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.settingsRepo = settingsRepo;
        this.logRepo = logRepo;
    }

    @Transactional(readOnly = true)
    public List<RecipeDto> matchRecipes(UUID userId, String query, CookingMethod method,
                                        Integer maxTimeMin, boolean prioritizeExpiring,
                                        boolean includeExpired) {
        int threshold = settingsRepo.findById(userId)
                .map(UserSettings::getExpiringThresholdDays)
                .orElse(3);
        LocalDate today = LocalDate.now();

        Set<UUID> excludedIds = new HashSet<>();
        for (ExcludedIngredient ex : excludedRepo.findByUserId(userId)) {
            excludedIds.add(ex.getProductId());
        }

        // Уже отсортированы по expiryDate ASC, createdAt ASC (BR-4, TBD-9)
        List<FridgeItem> allFridge = fridgeRepo.findByUserUserIdOrderByExpiryDateAscCreatedAtAsc(userId);
        Map<UUID, List<FridgeItem>> fridgeByProduct = new HashMap<>();
        for (FridgeItem item : allFridge) {
            LocalDate exp = item.getExpiryDate() != null ? item.getExpiryDate() : today;
            if (!includeExpired && exp.isBefore(today)) {
                continue; // TBD-10: просроченные не участвуют без подтверждения
            }
            fridgeByProduct.computeIfAbsent(item.getProduct().getProductId(), k -> new ArrayList<>()).add(item);
        }

        List<RecipeDto> result = new ArrayList<>();
        String q = query != null ? query.trim().toLowerCase() : "";

        for (Recipe recipe : recipeRepo.findAll()) {
            if (!q.isEmpty() && !recipe.getTitle().toLowerCase().contains(q)) continue;
            if (method != null && recipe.getCookingMethod() != method) continue;
            if (maxTimeMin != null && recipe.getCookTimeMin() > maxTimeMin) continue;

            boolean containsExcluded = recipe.getIngredients().stream()
                    .anyMatch(ing -> excludedIds.contains(ing.getProduct().getProductId()));
            if (containsExcluded) continue;

            int expiringMatched = 0;
            int matched = 0;
            List<String> priorityNotes = new ArrayList<>();
            List<RecipeIngredientDto> ingDtos = new ArrayList<>();

            for (RecipeIngredient ing : recipe.getIngredients()) {
                UUID pid = ing.getProduct().getProductId();
                List<String> subNames = ing.getSubstitutions().stream()
                        .map(s -> s.getProduct().getName())
                        .toList();

                FridgeItem bestBatch = pickFirstBatch(fridgeByProduct.get(pid));
                String usedSub = null;

                if (bestBatch == null) {
                    // Поиск среди допустимых замен (RCP.Замены.Учёт)
                    for (IngredientSubstitution sub : ing.getSubstitutions()) {
                        if (excludedIds.contains(sub.getProduct().getProductId())) continue;
                        FridgeItem subBatch = pickFirstBatch(fridgeByProduct.get(sub.getProduct().getProductId()));
                        if (subBatch != null) {
                            bestBatch = subBatch;
                            usedSub = sub.getProduct().getName();
                            break;
                        }
                    }
                }

                boolean inFridge = bestBatch != null;
                boolean isExpiring = false;
                if (inFridge) {
                    matched++;
                    LocalDate exp = bestBatch.getExpiryDate() != null ? bestBatch.getExpiryDate() : today;
                    long daysLeft = ChronoUnit.DAYS.between(today, exp);
                    isExpiring = daysLeft <= threshold;
                    if (isExpiring) {
                        expiringMatched++;
                        String label = bestBatch.getProduct().getName() + " (до " + exp.format(DATE_FMT) + ")";
                        if (fridgeByProduct.getOrDefault(bestBatch.getProduct().getProductId(), List.of()).size() > 1) {
                            label += " — взять первым!";
                        }
                        priorityNotes.add(label);
                    }
                }

                ingDtos.add(new RecipeIngredientDto(
                        pid,
                        ing.getProduct().getName(),
                        ing.getQuantity(),
                        ing.getUnit(),
                        ing.getUnit().getLabel(),
                        inFridge,
                        isExpiring,
                        subNames,
                        usedSub
                ));
            }

            result.add(new RecipeDto(
                    recipe.getRecipeId(),
                    recipe.getTitle(),
                    recipe.getCookTimeMin(),
                    recipe.getCookingMethod(),
                    recipe.getCookingMethod().getLabel(),
                    recipe.getBaseServings(),
                    recipe.getInstructions(),
                    expiringMatched,
                    matched,
                    recipe.getIngredients().size(),
                    priorityNotes,
                    ingDtos
            ));
        }

        Comparator<RecipeDto> cmp = prioritizeExpiring
                ? Comparator.comparingInt(RecipeDto::expiringMatchedCount).reversed()
                .thenComparingDouble((RecipeDto r) -> r.totalIngredients() == 0 ? 0.0 : (double) r.matchedCount() / r.totalIngredients()).reversed()
                .thenComparingInt(RecipeDto::cookTimeMin)
                : Comparator.comparingDouble((RecipeDto r) -> r.totalIngredients() == 0 ? 0.0 : (double) r.matchedCount() / r.totalIngredients()).reversed()
                .thenComparingInt(RecipeDto::cookTimeMin);

        result.sort(cmp);
        return result;
    }

    private FridgeItem pickFirstBatch(List<FridgeItem> batches) {
        if (batches == null || batches.isEmpty()) return null;
        return batches.get(0); // Первая запись — самая ранняя по сроку годности (BR-4)
    }

    public StartCookingResponse startCooking(UUID userId, UUID recipeId, StartCookingRequest req) {
        Recipe recipe = recipeRepo.findById(recipeId)
                .orElseThrow(() -> new IllegalArgumentException("Рецепт не найден"));
        int servings = (req != null && req.servings() != null && req.servings() > 0)
                ? req.servings() : recipe.getBaseServings();

        logRepo.save(new AppEventLog(userId, EventType.START_COOKING,
                "Рецепт: " + recipe.getTitle() + ", порций: " + servings));

        int deducted = 0;
        if (req != null && req.deductFromFridge()) {
            BigDecimal factor = BigDecimal.valueOf(servings)
                    .divide(BigDecimal.valueOf(recipe.getBaseServings()), 4, RoundingMode.HALF_UP);
            List<FridgeItem> fridge = fridgeRepo.findByUserUserIdOrderByExpiryDateAscCreatedAtAsc(userId);
            LocalDate today = LocalDate.now();

            for (RecipeIngredient ing : recipe.getIngredients()) {
                BigDecimal neededBase = ing.getUnit().toBase(ing.getQuantity().multiply(factor));
                for (FridgeItem item : fridge) {
                    if (!item.getProduct().getProductId().equals(ing.getProduct().getProductId())) continue;
                    if (item.getExpiryDate() != null && item.getExpiryDate().isBefore(today)) continue;
                    if (!item.getUnit().isCompatibleWith(ing.getUnit())) continue;
                    if (item.getQuantity().compareTo(BigDecimal.ZERO) <= 0) continue;

                    BigDecimal haveBase = item.getUnit().toBase(item.getQuantity());
                    if (haveBase.compareTo(neededBase) <= 0) {
                        neededBase = neededBase.subtract(haveBase);
                        item.setQuantity(BigDecimal.ZERO);
                        fridgeRepo.delete(item);
                        deducted++;
                    } else {
                        BigDecimal remainBase = haveBase.subtract(neededBase);
                        BigDecimal remainInUnit = remainBase.divide(item.getUnit().getFactorToBase(), 2, RoundingMode.HALF_UP);
                        item.setQuantity(remainInUnit);
                        fridgeRepo.save(item);
                        neededBase = BigDecimal.ZERO;
                        deducted++;
                    }
                    if (neededBase.compareTo(BigDecimal.ZERO) <= 0) break;
                }
            }
        }
        return new StartCookingResponse("Приятного приготовления! Нажатие зафиксировано.", deducted);
    }

    public RecipeDto createRecipe(UUID adminId, CreateRecipeRequest req) {
        User user = userRepo.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
        if (user.getRole() != Role.ADMIN) {
            throw new SecurityException("Только администратор может загружать рецепты (SEC-3)");
        }
        if (req.title() == null || req.title().isBlank() || req.cookTimeMin() == null || req.cookTimeMin() <= 0) {
            throw new IllegalArgumentException("Заполните название и время приготовления > 0");
        }

        Recipe recipe = new Recipe();
        recipe.setTitle(req.title().trim());
        recipe.setCookTimeMin(req.cookTimeMin());
        recipe.setCookingMethod(req.cookingMethod() != null ? req.cookingMethod() : CookingMethod.BOIL);
        recipe.setBaseServings(req.baseServings() != null && req.baseServings() > 0 ? req.baseServings() : 2);
        recipe.setInstructions(req.instructions() != null ? req.instructions() : "Смешать ингредиенты и приготовить.");

        if (req.ingredients() != null) {
            for (CreateIngredientReq ingReq : req.ingredients()) {
                Product p = productRepo.findById(ingReq.productId())
                        .orElseThrow(() -> new IllegalArgumentException("Продукт не найден"));
                RecipeIngredient ri = new RecipeIngredient();
                ri.setRecipe(recipe);
                ri.setProduct(p);
                ri.setQuantity(ingReq.quantity());
                ri.setUnit(ingReq.unit());

                if (ingReq.substitutionProductIds() != null) {
                    for (UUID subId : ingReq.substitutionProductIds()) {
                        productRepo.findById(subId).ifPresent(subProd -> {
                            IngredientSubstitution sub = new IngredientSubstitution();
                            sub.setRecipeIngredient(ri);
                            sub.setProduct(subProd);
                            ri.getSubstitutions().add(sub);
                        });
                    }
                }
                recipe.getIngredients().add(ri);
            }
        }

        Recipe saved = recipeRepo.save(recipe);
        return new RecipeDto(saved.getRecipeId(), saved.getTitle(), saved.getCookTimeMin(),
                saved.getCookingMethod(), saved.getCookingMethod().getLabel(),
                saved.getBaseServings(), saved.getInstructions(), 0, 0, saved.getIngredients().size(),
                List.of(), List.of());
    }
}