package com.demo.wellness_center.adapter.persistence.entity;

import com.demo.wellness_center.domain.enums.DifficultyLevel;
import com.demo.wellness_center.domain.enums.ServiceType;
import com.demo.wellness_center.domain.models.Slot;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "wellness_services")
@Getter
@Setter
public class WellnessServiceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String serviceName;

    @Column(nullable = false, unique = true)
    private String slug;

    private String shortDescription;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String benefits;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceType serviceType;

    @Enumerated(EnumType.STRING)
    private DifficultyLevel difficultyLevel;

    private String serviceImageUrl;
    private String serviceImagePublicId;

    @Column(nullable = false)
    private Integer maxParticipants;

    private Boolean isActive;
    private Boolean isFeatured;
    private Integer displayOrder;

    // Weekly session templates stored as JSONB (no extra entity).
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Slot> availabilitySlots;

    private UUID createdBy;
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
