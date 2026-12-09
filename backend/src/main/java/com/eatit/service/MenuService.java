package com.eatit.service;


import com.eatit.dto.EatItDtos.*;
import com.eatit.model.enums.EventType;
import com.eatit.model.enums.Unit;
import com.eatit.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import com.eatit.model.entity.*;

@Service
@Transactional
public class MenuService {

    private final WeeklyMenuRepository menuRepo;
    private final MenuEntryRepository entryRepo;
    private final ShoppingListRepository shoppingListRepo;
    private final ShoppingItemRepository shoppingItemRepo;
    private final FridgeItemRepository fridgeRepo;
    private final RecipeRepository recipeRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final AppEventLogRepository logRepo;

    public MenuService(WeeklyMenuRepository menuRepo, MenuEntryRepository entryRepo,
                       ShoppingListRepository shoppingListRepo, ShoppingItemRepository shoppingItemRepo,
                       FridgeItemRepository fridgeRepo, RecipeRepository recipeRepo,
                       ProductRepository productRepo, UserRepository userRepo,
                       AppEventLogRepository logRepo) {
        this.menuRepo = menuRepo;
        this.entryRepo = entryRepo;
        this.shoppingListRepo = shoppingListRepo;
        this.shoppingItemRepo = shoppingItemRepo;
        this.fridgeRepo = fridgeRepo;
        this.recipeRepo = recipeRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.logRepo = logRepo;
    }

    private WeeklyMenu getOrCreateMenu(UUID userId) {
        return menuRepo.findByUserUserId(userId).orElseGet(() -> {
            User user = userRepo.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
            WeeklyMenu menu = new WeeklyMenu();
            menu.setUser(user);
            return menuRepo.save(menu);
        });
    }

    @Transactional(readOnly = true)
    public List<MenuEntryDto> getMenuEntries(UUID userId) {
        return menuRepo.findByUserUserId(userId)
                .map(menu -> entryRepo.findByWeeklyMenuWeeklyMenuIdOrderByDayOfWeekAsc(menu.getWeeklyMenuId())
                        .stream()
                        .map(e -> new MenuEntryDto(
                                e.getMenuEntryId(),
                                e.getDayOfWeek(),
                                e.getRecipe().getRecipeId(),
                                e.getRecipe().getTitle(),
                                e.getRecipe().getCookTimeMin(),
                                e.getServings()
                        )).toList())
                .orElse(List.of());
    }

    public MenuEntryDto addEntry(UUID userId, AddMenuEntryRequest req) {
        if (req.dayOfWeek() == null || req.dayOfWeek() < 1 || req.dayOfWeek() > 7) {
            throw new IllegalArgumentException("День недели должен быть от 1 до 7");
        }
        int servings = (req.servings() != null && req.servings() > 0) ? req.servings() : 2;
        WeeklyMenu menu = getOrCreateMenu(userId);
        Recipe recipe = recipeRepo.findById(req.recipeId())
                .orElseThrow(() -> new IllegalArgumentException("Рецепт не найден"));

        MenuEntry entry = new MenuEntry();
        entry.setWeeklyMenu(menu);
        entry.setRecipe(recipe);
        entry.setDayOfWeek(req.dayOfWeek());
        entry.setServings(servings);
        MenuEntry saved = entryRepo.save(entry);

        return new MenuEntryDto(saved.getMenuEntryId(), saved.getDayOfWeek(),
                recipe.getRecipeId(), recipe.getTitle(), recipe.getCookTimeMin(), saved.getServings());
    }

    public void deleteEntry(UUID userId, UUID entryId) {
        MenuEntry entry = entryRepo.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Запись меню не найдена"));
        if (!entry.getWeeklyMenu().getUser().getUserId().equals(userId)) {
            throw new SecurityException("Нет доступа");
        }
        entryRepo.delete(entry);
    }

    public List<ShoppingItemDto> generateShoppingList(UUID userId) {
        WeeklyMenu menu = getOrCreateMenu(userId);
        List<MenuEntry> entries = entryRepo.findByWeeklyMenuWeeklyMenuIdOrderByDayOfWeekAsc(menu.getWeeklyMenuId());

        // Суммарная потребность по productId (в базовых единицах)
        Map<UUID, BigDecimal> needBase = new LinkedHashMap<>();
        Map<UUID, Unit> baseUnitByProduct = new HashMap<>();

        for (MenuEntry entry : entries) {
            Recipe recipe = entry.getRecipe();
            BigDecimal factor = BigDecimal.valueOf(entry.getServings())
                    .divide(BigDecimal.valueOf(recipe.getBaseServings()), 4, RoundingMode.HALF_UP);
            for (RecipeIngredient ing : recipe.getIngredients()) {
                UUID pid = ing.getProduct().getProductId();
                BigDecimal amount = ing.getUnit().toBase(ing.getQuantity().multiply(factor));
                needBase.merge(pid, amount, BigDecimal::add);
                baseUnitByProduct.putIfAbsent(pid, ing.getUnit().getBaseUnit());
            }
        }

        // Остатки в холодильнике (только непросроченные)
        LocalDate today = LocalDate.now();
        Map<UUID, BigDecimal> haveBase = new HashMap<>();
        for (FridgeItem item : fridgeRepo.findByUserUserIdOrderByExpiryDateAscCreatedAtAsc(userId)) {
            if (item.getExpiryDate() != null && item.getExpiryDate().isBefore(today)) continue;
            UUID pid = item.getProduct().getProductId();
            Unit targetBase = baseUnitByProduct.get(pid);
            if (targetBase != null && item.getUnit().isCompatibleWith(targetBase)) {
                haveBase.merge(pid, item.getUnit().toBase(item.getQuantity()), BigDecimal::add);
            }
        }

        ShoppingList list = shoppingListRepo.findByWeeklyMenuWeeklyMenuId(menu.getWeeklyMenuId())
                .orElseGet(() -> {
                    ShoppingList sl = new ShoppingList();
                    sl.setWeeklyMenu(menu);
                    return shoppingListRepo.save(sl);
                });

        shoppingItemRepo.deleteByShoppingListShoppingListId(list.getShoppingListId());

        List<ShoppingItemDto> result = new ArrayList<>();
        for (Map.Entry<UUID, BigDecimal> e : needBase.entrySet()) {
            UUID pid = e.getKey();
            BigDecimal missing = e.getValue().subtract(haveBase.getOrDefault(pid, BigDecimal.ZERO));
            if (missing.compareTo(BigDecimal.ZERO) <= 0) continue;

            Product product = productRepo.findById(pid).orElseThrow();
            Unit outUnit = baseUnitByProduct.get(pid);
            BigDecimal outQty = missing;

            if (outUnit == Unit.G && missing.compareTo(new BigDecimal("1000")) >= 0) {
                outUnit = Unit.KG;
                outQty = missing.divide(new BigDecimal("1000"), 2, RoundingMode.HALF_UP);
            } else if (outUnit == Unit.ML && missing.compareTo(new BigDecimal("1000")) >= 0) {
                outUnit = Unit.L;
                outQty = missing.divide(new BigDecimal("1000"), 2, RoundingMode.HALF_UP);
            } else {
                outQty = outQty.setScale(outUnit == Unit.PCS ? 0 : 1, RoundingMode.CEILING);
            }

            ShoppingItem si = new ShoppingItem();
            si.setShoppingList(list);
            si.setProduct(product);
            si.setQuantity(outQty);
            si.setUnit(outUnit);
            si.setChecked(false);
            ShoppingItem saved = shoppingItemRepo.save(si);

            result.add(new ShoppingItemDto(saved.getShoppingItemId(), pid, product.getName(),
                    saved.getQuantity(), saved.getUnit(), saved.getUnit().getLabel(), saved.isChecked()));
        }

        logRepo.save(new AppEventLog(userId, EventType.SHOPPING_LIST_CREATED,
                "Позиций: " + result.size()));
        return result;
    }

    @Transactional(readOnly = true)
    public List<ShoppingItemDto> getShoppingList(UUID userId) {
        return menuRepo.findByUserUserId(userId)
                .flatMap(m -> shoppingListRepo.findByWeeklyMenuWeeklyMenuId(m.getWeeklyMenuId()))
                .map(sl -> shoppingItemRepo.findByShoppingListShoppingListId(sl.getShoppingListId())
                        .stream()
                        .map(si -> new ShoppingItemDto(
                                si.getShoppingItemId(),
                                si.getProduct().getProductId(),
                                si.getProduct().getName(),
                                si.getQuantity(),
                                si.getUnit(),
                                si.getUnit().getLabel(),
                                si.isChecked()
                        )).toList())
                .orElse(List.of());
    }

    public ShoppingItemDto toggleShoppingItem(UUID userId, UUID itemId) {
        ShoppingItem item = shoppingItemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Позиция покупок не найдена"));
        if (!item.getShoppingList().getWeeklyMenu().getUser().getUserId().equals(userId)) {
            throw new SecurityException("Нет доступа");
        }
        item.setChecked(!item.isChecked());
        ShoppingItem saved = shoppingItemRepo.save(item);
        if (saved.isChecked()) {
            logRepo.save(new AppEventLog(userId, EventType.SHOPPING_ITEM_CHECKED,
                    saved.getProduct().getName()));
        }
        return new ShoppingItemDto(saved.getShoppingItemId(), saved.getProduct().getProductId(),
                saved.getProduct().getName(), saved.getQuantity(), saved.getUnit(),
                saved.getUnit().getLabel(), saved.isChecked());
    }
}
