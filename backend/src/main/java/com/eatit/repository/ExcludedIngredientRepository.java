package com.eatit.repository;

import com.eatit.model.entity.ExcludedIngredient;
import com.eatit.model.entity.ExcludedIngredientId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ExcludedIngredientRepository extends JpaRepository<ExcludedIngredient, ExcludedIngredientId> {
    List<ExcludedIngredient> findByUserId(UUID userId);
}