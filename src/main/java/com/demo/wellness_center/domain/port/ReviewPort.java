package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.domain.models.Review;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewPort {
    Review save(Review review);
    Optional<Review> findById(UUID id);
    boolean existsByAppointmentId(UUID appointmentId);

    /** Any filter may be null. Public lists use approved=true, visible=true. */
    List<Review> search(UUID serviceId, Boolean approved, Boolean visible, int page, int size);

    List<Review> findByUser(UUID userId, int page, int size);

    /** Approved + visible reviews rated 4 or more, best and newest first. */
    List<Review> findFeatured(int limit);
}