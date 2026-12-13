package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.domain.models.Review;
import org.springframework.beans.BeanUtils;

public class ReviewEntity {

    public static Review toDomain(ReviewEntity e) {
        Review r = new Review();
        BeanUtils.copyProperties(e, r);
        return r;
    }

    public static ReviewEntity toEntity(Review r) {
        ReviewEntity e = new ReviewEntity();
        BeanUtils.copyProperties(r, e);
        return e;
    }

}