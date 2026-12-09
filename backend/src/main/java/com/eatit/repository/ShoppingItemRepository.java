package com.eatit.repository;

import com.eatit.model.entity.ShoppingItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ShoppingItemRepository extends JpaRepository<ShoppingItem, UUID> {
    List<ShoppingItem> findByShoppingListShoppingListId(UUID shoppingListId);
    void deleteByShoppingListShoppingListId(UUID shoppingListId);
}