package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.AppointmentEntity;
import com.demo.wellness_center.domain.models.Appointment;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {
    public static Appointment toDomain(AppointmentEntity e) {
        Appointment a = new Appointment();
        BeanUtils.copyProperties(e, a);
        return a;
    }

    public static AppointmentEntity toEntity(Appointment a) {
        AppointmentEntity e = new AppointmentEntity();
        BeanUtils.copyProperties(a, e);
        return e;
    }
}
