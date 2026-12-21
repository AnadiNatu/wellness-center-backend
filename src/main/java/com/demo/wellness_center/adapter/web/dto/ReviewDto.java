package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.models.Review;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.UUID;

public class ReviewDto {

    public record ReviewRequest(
            @NotNull UUID appointmentId,
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = 150) String title,
            @Size(max = 2000) String comment) {
    }

    public record ReviewUpdateRequest(
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = 150) String title,
            @Size(max = 2000) String comment) {
    }

    public record ReplyRequest(@NotBlank @Size(max = 2000) String reply) {
    }

    public record ReviewResponse(
            UUID id, UUID serviceId, String serviceName,
            UUID userId, UUID appointmentId,                 // admin / owner only
            String reviewerName, Integer rating, String title, String comment, String adminReply,
            Boolean isApproved, Boolean isVisible,           // admin / owner only
            LocalDateTime createdAt, LocalDateTime updatedAt) {

        /**
         * full=false is the public view: no ids, no moderation flags.
         */
        public static ReviewResponse of(Review r, String serviceName, String reviewerName, boolean full) {
            return new ReviewResponse(r.getId(), r.getServiceId(), serviceName,
                    full ? r.getUserId() : null, full ? r.getAppointmentId() : null,
                    reviewerName, r.getRating(), r.getTitle(), r.getComment(), r.getAdminReply(),
                    full ? r.getApproved() : null, full ? r.getVisible() : null,
                    r.getCreatedAt(), r.getUpdatedAt());
        }

    }
}