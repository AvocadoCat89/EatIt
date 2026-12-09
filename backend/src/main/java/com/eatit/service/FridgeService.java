package com.eatit.service;


import com.eatit.dto.EatItDtos.*;
import com.eatit.model.entity.*;
import com.eatit.model.enums.EventType;
import com.eatit.model.enums.ExpirySource;
import com.eatit.model.enums.Unit;
import com.eatit.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FridgeService {

    private final FridgeItemRepository fridgeRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final UserSettingsRepository settingsRepo;
    private final AppEventLogRepository logRepo;

    public FridgeService(FridgeItemRepository fridgeRepo, ProductRepository productRepo,
                         UserRepository userRepo, UserSettingsRepository settingsRepo,
                         AppEventLogRepository logRepo) {
        this.fridgeRepo = fridgeRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.settingsRepo = settingsRepo;
        this.logRepo = logRepo;
    }

    public int getThresholdDays(UUID userId) {
        return settingsRepo.findById(userId)
                .map(UserSettings::getExpiringThresholdDays)
                .orElse(3);
    }

    @Transactional(readOnly = true)
    public List<FridgeItemDto> getUserFridge(UUID userId) {
        int threshold = getThresholdDays(userId);
        LocalDate today = LocalDate.now();
        return fridgeRepo.findByUserUserIdOrderByExpiryDateAscCreatedAtAsc(userId).stream()
                .map(item -> toDto(item, today, threshold, false))
                .toList();
    }

    public FridgeItemDto addItem(UUID userId, AddFridgeItemRequest req) {
        if (req.quantity() == null || req.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Укажите количество больше нуля (BR-1)");
        }
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        Product product;
        if (req.productId() != null) {
            product = productRepo.findById(req.productId())
                    .orElseThrow(() -> new IllegalArgumentException("Продукт не найден в справочнике"));
        } else if (req.customProductName() != null && !req.customProductName().isBlank()) {
            String cleanName = req.customProductName().trim();
            product = productRepo.findByNameIgnoreCase(cleanName).orElseGet(() -> {
                Product p = new Product();
                p.setName(cleanName);
                p.setDefaultShelfLifeDays(7);
                p.setDefaultUnit(req.unit() != null ? req.unit() : Unit.PCS);
                return productRepo.save(p);
            });
        } else {
            throw new IllegalArgumentException("Укажите название продукта или выберите его из справочника");
        }

        Unit unit = req.unit() != null ? req.unit() : product.getDefaultUnit();
        boolean autoFilled = (req.expiryDate() == null);
        LocalDate expiryDate = autoFilled
                ? LocalDate.now().plusDays(product.getDefaultShelfLifeDays())
                : req.expiryDate();

        FridgeItem item = new FridgeItem();
        item.setUser(user);
        item.setProduct(product);
        item.setQuantity(req.quantity());
        item.setUnit(unit);
        item.setExpiryDate(expiryDate);
        item.setExpirySource(autoFilled ? ExpirySource.DICTIONARY : ExpirySource.USER);

        int threshold = getThresholdDays(userId);
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
        item.setExpiring(daysLeft >= 0 && daysLeft <= threshold);

        FridgeItem saved = fridgeRepo.save(item);
        return toDto(saved, LocalDate.now(), threshold, autoFilled);
    }

    public FridgeItemDto updateQuantity(UUID userId, UUID itemId, BigDecimal newQty) {
        if (newQty == null || newQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Количество должно быть больше нуля");
        }
        FridgeItem item = fridgeRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Продукт не найден"));
        if (!item.getUser().getUserId().equals(userId)) {
            throw new SecurityException("Нет доступа к чужому холодильнику");
        }
        item.setQuantity(newQty);
        FridgeItem saved = fridgeRepo.save(item);
        return toDto(saved, LocalDate.now(), getThresholdDays(userId), false);
    }

    public void deleteItem(UUID userId, UUID itemId) {
        FridgeItem item = fridgeRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Продукт не найден"));
        if (!item.getUser().getUserId().equals(userId)) {
            throw new SecurityException("Нет доступа к чужому холодильнику");
        }
        fridgeRepo.delete(item);
    }

    public void logError(UUID userId, EventType type, String message) {
        logRepo.save(new AppEventLog(userId, type, message));
    }

    private FridgeItemDto toDto(FridgeItem item, LocalDate today, int threshold, boolean autoFilled) {
        LocalDate exp = item.getExpiryDate() != null ? item.getExpiryDate() : today;
        long daysLeft = ChronoUnit.DAYS.between(today, exp);
        boolean expired = daysLeft < 0;
        boolean expiring = !expired && daysLeft <= threshold;
        return new FridgeItemDto(
                item.getFridgeItemId(),
                item.getProduct().getProductId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnit(),
                item.getUnit().getLabel(),
                exp,
                item.getExpirySource(),
                expiring,
                expired,
                daysLeft,
                autoFilled
        );
    }
}