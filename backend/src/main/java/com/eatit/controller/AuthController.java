package com.eatit.controller;


import com.eatit.dto.EatItDtos.*;
import com.eatit.model.entity.*;
import com.eatit.repository.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserRepository userRepo;
    private final UserSettingsRepository settingsRepo;
    private final ProductRepository productRepo;
    private final ExcludedIngredientRepository excludedRepo;

    public AuthController(UserRepository userRepo, UserSettingsRepository settingsRepo,
                          ProductRepository productRepo, ExcludedIngredientRepository excludedRepo) {
        this.userRepo = userRepo;
        this.settingsRepo = settingsRepo;
        this.productRepo = productRepo;
        this.excludedRepo = excludedRepo;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@RequestBody LoginRequest req) {
        User user = userRepo.findByUsername(req.username())
                .orElseThrow(() -> new IllegalArgumentException("Неверный логин или пароль"));
        if (!user.getPassword().equals(req.password())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        int threshold = settingsRepo.findById(user.getUserId())
                .map(UserSettings::getExpiringThresholdDays).orElse(3);
        return new LoginResponse(user.getUserId(), user.getUsername(), user.getRole(), threshold);
    }

    @GetMapping("/products")
    public List<ProductDto> getProducts() {
        return productRepo.findAllByOrderByNameAsc().stream()
                .map(p -> new ProductDto(p.getProductId(), p.getName(),
                        p.getDefaultShelfLifeDays(), p.getDefaultUnit(), p.getDefaultUnit().getLabel()))
                .toList();
    }

    @GetMapping("/settings")
    public SettingsDto getSettings(@RequestHeader("X-User-Id") UUID userId) {
        int days = settingsRepo.findById(userId)
                .map(UserSettings::getExpiringThresholdDays).orElse(3);
        return new SettingsDto(days);
    }

    @PutMapping("/settings")
    public SettingsDto updateSettings(@RequestHeader("X-User-Id") UUID userId, @RequestBody SettingsDto req) {
        if (req.expiringThresholdDays() == null || req.expiringThresholdDays() < 0) {
            throw new IllegalArgumentException("Порог дней должен быть >= 0");
        }
        UserSettings s = settingsRepo.findById(userId).orElse(new UserSettings(userId, 3));
        s.setExpiringThresholdDays(req.expiringThresholdDays());
        settingsRepo.save(s);
        return new SettingsDto(s.getExpiringThresholdDays());
    }

    @GetMapping("/excluded")
    public List<ProductDto> getExcluded(@RequestHeader("X-User-Id") UUID userId) {
        return excludedRepo.findByUserId(userId).stream()
                .map(ex -> productRepo.findById(ex.getProductId()).orElse(null))
                .filter(p -> p != null)
                .map(p -> new ProductDto(p.getProductId(), p.getName(),
                        p.getDefaultShelfLifeDays(), p.getDefaultUnit(), p.getDefaultUnit().getLabel()))
                .toList();
    }

    @PostMapping("/excluded/{productId}")
    public void addExcluded(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID productId) {
        excludedRepo.save(new ExcludedIngredient(userId, productId));
    }

    @DeleteMapping("/excluded/{productId}")
    public void removeExcluded(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID productId) {
        excludedRepo.deleteById(new ExcludedIngredientId(userId, productId));
    }
}