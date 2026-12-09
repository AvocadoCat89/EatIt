package com.eatit.controller;


import com.eatit.dto.EatItDtos.*;
import com.eatit.service.FridgeService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/fridge")
@CrossOrigin(origins = "*")
public class FridgeController {

    private final FridgeService fridgeService;

    public FridgeController(FridgeService fridgeService) {
        this.fridgeService = fridgeService;
    }

    @GetMapping
    public List<FridgeItemDto> list(@RequestHeader("X-User-Id") UUID userId) {
        return fridgeService.getUserFridge(userId);
    }

    @PostMapping
    public FridgeItemDto add(@RequestHeader("X-User-Id") UUID userId, @RequestBody AddFridgeItemRequest req) {
        return fridgeService.addItem(userId, req);
    }

    @PutMapping("/{id}")
    public FridgeItemDto update(@RequestHeader("X-User-Id") UUID userId,
                                @PathVariable UUID id,
                                @RequestBody UpdateFridgeQuantityRequest req) {
        return fridgeService.updateQuantity(userId, id, req.quantity());
    }

    @DeleteMapping("/{id}")
    public void delete(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
        fridgeService.deleteItem(userId, id);
    }
}