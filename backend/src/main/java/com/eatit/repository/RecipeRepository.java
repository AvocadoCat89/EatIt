package com.eatit.repository;

import com.eatit.model.entity.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {}