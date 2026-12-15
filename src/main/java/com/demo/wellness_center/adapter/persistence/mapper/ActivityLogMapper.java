package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.ActivityLogEntity;
import com.demo.wellness_center.domain.models.ActivityLog;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ActivityLogMapper {
    public static ActivityLog toDomain(ActivityLogEntity e) {
        ActivityLog l = new ActivityLog();
        BeanUtils.copyProperties(e, l);
        return l;
    }

    public static ActivityLogEntity toEntity(ActivityLog l) {
        ActivityLogEntity e = new ActivityLogEntity();
        BeanUtils.copyProperties(l, e);
        return e;
    }
}