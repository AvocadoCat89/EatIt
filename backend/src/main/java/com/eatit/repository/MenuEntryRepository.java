package com.eatit.repository;

import com.eatit.model.entity.MenuEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MenuEntryRepository extends JpaRepository<MenuEntry, UUID> {
    List<MenuEntry> findByWeeklyMenuWeeklyMenuIdOrderByDayOfWeekAsc(UUID weeklyMenuId);
}