package com.eatit.repository;

import com.eatit.model.entity.AppEventLog;
import com.eatit.model.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AppEventLogRepository extends JpaRepository<AppEventLog, UUID> {
    long countByEventType(EventType eventType);
    List<AppEventLog> findTop50ByOrderByCreatedAtDesc();
}
