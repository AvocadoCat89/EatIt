package com.eatit.controller;



import com.eatit.dto.EatItDtos.*;
import com.eatit.model.enums.CookingMethod;
import com.eatit.service.RecipeService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/recipes")
@CrossOrigin(origins = "*")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping("/match")
    public List<RecipeDto> match(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) CookingMethod cookingMethod,
            @RequestParam(required = false) Integer maxTimeMin,
            @RequestParam(defaultValue = "true") boolean prioritizeExpiring,
            @RequestParam(defaultValue = "false") boolean includeExpired) {
        return recipeService.matchRecipes(userId, query, cookingMethod, maxTimeMin, prioritizeExpiring, includeExpired);
    }

    @PostMapping("/{id}/start-cooking")
    public StartCookingResponse startCooking(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @RequestBody(required = false) StartCookingRequest req) {
        return recipeService.startCooking(userId, id, req);
    }
}