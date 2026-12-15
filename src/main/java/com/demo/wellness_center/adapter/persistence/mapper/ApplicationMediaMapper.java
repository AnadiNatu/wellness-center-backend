package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.ApplicationMediaEntity;
import com.demo.wellness_center.domain.models.ApplicationMedia;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class ApplicationMediaMapper {
    public static ApplicationMedia toDomain(ApplicationMediaEntity e) {
        ApplicationMedia m = new ApplicationMedia();
        BeanUtils.copyProperties(e, m);
        m.setActive(e.getIsActive());
        m.setFeatured(e.getIsFeatured());
        return m;
    }

    public static ApplicationMediaEntity toEntity(ApplicationMedia m) {
        ApplicationMediaEntity e = new ApplicationMediaEntity();
        BeanUtils.copyProperties(m, e);
        e.setIsActive(m.getActive());
        e.setIsFeatured(m.getFeatured());
        return e;
    }
}
