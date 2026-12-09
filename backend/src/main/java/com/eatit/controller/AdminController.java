package com.eatit.controller;


import com.eatit.dto.EatItDtos.*;
import com.eatit.model.entity.*;
import com.eatit.model.enums.EventType;
import com.eatit.model.enums.Role;
import com.eatit.repository.*;
import com.eatit.service.RecipeService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AdminController {

    private final RecipeService recipeService;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final ShoppingItemRepository shoppingItemRepo;
    private final AppEventLogRepository logRepo;

    public AdminController(RecipeService recipeService, ProductRepository productRepo,
                           UserRepository userRepo, ShoppingItemRepository shoppingItemRepo,
                           AppEventLogRepository logRepo) {
        this.recipeService = recipeService;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.shoppingItemRepo = shoppingItemRepo;
        this.logRepo = logRepo;
    }

    @PostMapping("/admin/recipes")
    public RecipeDto createRecipe(@RequestHeader("X-User-Id") UUID adminId, @RequestBody CreateRecipeRequest req) {
        return recipeService.createRecipe(adminId, req);
    }

    @PostMapping("/admin/products")
    public ProductDto createProduct(@RequestHeader("X-User-Id") UUID adminId, @RequestBody CreateProductRequest req) {
        User admin = userRepo.findById(adminId).orElseThrow();
        if (admin.getRole() != Role.ADMIN) {
            throw new SecurityException("Доступ только для администратора");
        }
        Product p = new Product();
        p.setName(req.name().trim());
        p.setDefaultShelfLifeDays(req.defaultShelfLifeDays());
        p.setDefaultUnit(req.defaultUnit());
        Product saved = productRepo.save(p);
        return new ProductDto(saved.getProductId(), saved.getName(), saved.getDefaultShelfLifeDays(),
                saved.getDefaultUnit(), saved.getDefaultUnit().getLabel());
    }

    @GetMapping("/admin/metrics")
    public MetricsDto getMetrics() {
        long starts = logRepo.countByEventType(EventType.START_COOKING);
        long lists = logRepo.countByEventType(EventType.SHOPPING_LIST_CREATED);
        List<ShoppingItem> allItems = shoppingItemRepo.findAll();
        long total = allItems.size();
        long checked = allItems.stream().filter(ShoppingItem::isChecked).count();
        double pct = total == 0 ? 0.0 : Math.round((checked * 1000.0) / total) / 10.0;
        long errors = logRepo.countByEventType(EventType.ERROR_SAVE)
                + logRepo.countByEventType(EventType.ERROR_EXPIRY)
                + logRepo.countByEventType(EventType.ERROR_SEARCH);

        return new MetricsDto(starts, lists, checked, total, pct, errors, logRepo.findTop50ByOrderByCreatedAtDesc());
    }

    @PostMapping("/logs/error")
    public void logError(@RequestHeader(value = "X-User-Id", required = false) UUID userId,
                         @RequestBody ErrorLogRequest req) {
        logRepo.save(new AppEventLog(userId, req.eventType(), req.message()));
    }
}