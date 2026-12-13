package com.demo.wellness_center.adapter.persistence.mapper;

import com.demo.wellness_center.adapter.persistence.entity.UserEntity;
import com.demo.wellness_center.domain.models.User;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    public User toDomain(UserEntity e) {
        User u = new User();
        BeanUtils.copyProperties(e, u);
        u.setActive(e.getIsActive());
        u.setApproved(e.getIsApproved());
        u.setBookingEnabled(e.getIsBookingEnabled());
        u.setReviewEnabled(e.getIsReviewEnabled());
        u.setNotificationEnabled(e.getIsNotificationEnabled());
        return u;
    }

    public static UserEntity toEntity(User u) {
        UserEntity e = new UserEntity();
        BeanUtils.copyProperties(u, e);
        e.setIsActive(u.getActive());
        e.setIsApproved(u.getApproved());
        e.setIsBookingEnabled(u.getBookingEnabled());
        e.setIsReviewEnabled(u.getReviewEnabled());
        e.setIsNotificationEnabled(u.getNotificationEnabled());
        return e;
    }
}