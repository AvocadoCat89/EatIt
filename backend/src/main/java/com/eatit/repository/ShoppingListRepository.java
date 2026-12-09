package com.eatit.repository;

import com.eatit.model.entity.ShoppingList;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ShoppingListRepository extends JpaRepository<ShoppingList, UUID> {
    Optional<ShoppingList> findByWeeklyMenuWeeklyMenuId(UUID weeklyMenuId);
}