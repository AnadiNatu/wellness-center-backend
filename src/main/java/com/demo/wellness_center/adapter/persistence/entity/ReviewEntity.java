package com.demo.wellness_center.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "reviews", indexes = {
        @Index(name = "idx_review_service", columnList = "service_id"),
        @Index(name = "idx_review_user", columnList = "user_id")})
@Getter
@Setter
public class ReviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    // unique: blocks a second review for the same appointment at database level
    @Column(name = "appointment_id", nullable = false, unique = true)
    private UUID appointmentId;

    @Column(nullable = false)
    private Integer rating;

    private String title;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(columnDefinition = "text")
    private String adminReply;

    private Boolean isApproved;
    private Boolean isVisible;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}