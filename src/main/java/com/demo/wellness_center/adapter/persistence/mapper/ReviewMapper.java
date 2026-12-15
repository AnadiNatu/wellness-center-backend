package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.ReviewEntity;
import com.demo.wellness_center.domain.models.Review;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {

    public static Review toDomain(ReviewEntity e) {
        Review r = new Review();
        BeanUtils.copyProperties(e, r);
        r.setApproved(e.getIsApproved());
        r.setVisible(e.getIsVisible());
        return r;
    }

    public static ReviewEntity toEntity(Review r) {
        ReviewEntity e = new ReviewEntity();
        BeanUtils.copyProperties(r, e);
        e.setIsApproved(r.getApproved());
        e.setIsVisible(r.getVisible());
        return e;
    }


}