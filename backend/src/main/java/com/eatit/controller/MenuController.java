package com.eatit.controller;



import com.eatit.dto.EatItDtos.*;
import com.eatit.service.MenuService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/menu")
@CrossOrigin(origins = "*")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public List<MenuEntryDto> getMenu(@RequestHeader("X-User-Id") UUID userId) {
        return menuService.getMenuEntries(userId);
    }

    @PostMapping("/entries")
    public MenuEntryDto addEntry(@RequestHeader("X-User-Id") UUID userId, @RequestBody AddMenuEntryRequest req) {
        return menuService.addEntry(userId, req);
    }

    @DeleteMapping("/entries/{id}")
    public void deleteEntry(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
        menuService.deleteEntry(userId, id);
    }

    @PostMapping("/shopping-list/generate")
    public List<ShoppingItemDto> generateShoppingList(@RequestHeader("X-User-Id") UUID userId) {
        return menuService.generateShoppingList(userId);
    }

    @GetMapping("/shopping-list")
    public List<ShoppingItemDto> getShoppingList(@RequestHeader("X-User-Id") UUID userId) {
        return menuService.getShoppingList(userId);
    }

    @PatchMapping("/shopping-list/items/{id}/toggle")
    public ShoppingItemDto toggleItem(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
        return menuService.toggleShoppingItem(userId, id);
    }
}