package com.eatit.repository;

import com.eatit.model.entity.FridgeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FridgeItemRepository extends JpaRepository<FridgeItem, UUID> {
    List<FridgeItem> findByUserUserIdOrderByExpiryDateAscCreatedAtAsc(UUID userId);
}