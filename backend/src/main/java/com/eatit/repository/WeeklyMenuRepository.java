package com.eatit.repository;

import com.eatit.model.entity.WeeklyMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface WeeklyMenuRepository extends JpaRepository<WeeklyMenu, UUID> {
    Optional<WeeklyMenu> findByUserUserId(UUID userId);
}