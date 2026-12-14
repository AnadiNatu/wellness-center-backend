package com.demo.wellness_center.adapter.persistence.entity;


import com.demo.wellness_center.domain.enums.MediaSection;
import com.demo.wellness_center.domain.enums.MediaType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "application_media", indexes =
@Index(name = "idx_media_section", columnList = "section, is_active, display_order"))
@Getter
@Setter
public class ApplicationMediaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, length = 1000)
    private String mediaUrl;

    private String publicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(name = "section", nullable = false)
    private MediaSection section;

    private String altText;

    @Column(name = "display_order")
    private Integer displayOrder;

    @Column(name = "is_active")
    private Boolean isActive;

    private Boolean isFeatured;
    private UUID uploadedBy;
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