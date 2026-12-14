package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ActivityLogPort {
    ActivityLog save(ActivityLog log);

    /** Any filter may be null. from is inclusive, to is exclusive. Newest first. */
    List<ActivityLog> search(UUID userId, UserRole role, String module, String entityType, UUID entityId, LocalDateTime from, LocalDateTime to, int page, int size);
}