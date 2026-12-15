package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.UserEntity;
import com.demo.wellness_center.adapter.persistence.entity.WellnessServiceEntity;
import com.demo.wellness_center.domain.models.User;
import com.demo.wellness_center.domain.models.WellnessService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class WellnessServiceMapper {
    public WellnessService toDomain(WellnessServiceEntity e) {
        WellnessService s = new WellnessService();
        BeanUtils.copyProperties(e, s);
        s.setActive(e.getIsActive());
        s.setFeatured(e.getIsFeatured());
        return s;
    }

    public static WellnessServiceEntity toEntity(WellnessService s) {
        WellnessServiceEntity e = new WellnessServiceEntity();
        BeanUtils.copyProperties(s, e);
        e.setIsActive(s.getActive());
        e.setIsFeatured(s.getFeatured());
        return e;
    }
}