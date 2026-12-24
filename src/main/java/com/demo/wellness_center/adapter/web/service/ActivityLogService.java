package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ActivityLogService {

    public void record(ActivityLog entry);
    public List<ActivityLogDto.ActivityLogResponse> search(UUID userId, UserRole role, String module, String entityType,
                                                           UUID entityId, LocalDate from, LocalDate to, int page, int size);
}