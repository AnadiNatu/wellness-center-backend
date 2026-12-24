package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.service.ActivityLogService;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;
import com.demo.wellness_center.domain.port.ActivityLogPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityLogServiceImpl implements ActivityLogService {

    private static final int MAX_SIZE = 200;

    private final ActivityLogPort port;

    /** Fire and forget: a failed log write must never break the user's request. */
    @Async
    @Override
    public void record(ActivityLog entry) {
        try {
            port.save(entry);
        } catch (Exception e) {
            log.warn("Could not save activity log {}: {}", entry.getAction(), e.getMessage());
        }
    }

    public List<ActivityLogDto.ActivityLogResponse> search(UUID userId, UserRole role, String module, String entityType,
                                                           UUID entityId, LocalDate from, LocalDate to, int page, int size) {
        return port.search(userId, role,
                        module == null || module.isBlank() ? null : module.trim().toUpperCase(),
                        entityType == null || entityType.isBlank() ? null : entityType.trim(),
                        entityId,
                        from == null ? null : from.atStartOfDay(),
                        to == null ? null : to.plusDays(1).atStartOfDay(),
                        Math.max(0, Math.min(page, 100_000)), Math.max(1, Math.min(size, MAX_SIZE)))
                .stream().map(ActivityLogDto.ActivityLogResponse::from).toList();
    }
}