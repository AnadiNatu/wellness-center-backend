package com.demo.wellness_center.adapter.persistence.entity;

import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.BookingType;
import com.demo.wellness_center.domain.models.Participant;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "appointments", indexes = {
        @Index(name = "idx_appt_user", columnList = "user_id"),
        @Index(name = "idx_appt_service", columnList = "service_id"),
        @Index(name = "idx_appt_session", columnList = "session_group_id"),
        @Index(name = "idx_appt_date", columnList = "appointment_date"),
        @Index(name = "idx_appt_status", columnList = "appointment_status")})
@Getter
@Setter
public class AppointmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_reference", nullable = false, unique = true)
    private String bookingReference;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "session_group_id", nullable = false)
    private UUID sessionGroupId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingType bookingType;

    @Column(nullable = false)
    private Integer numberOfParticipants;

    private Integer maxParticipants;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Participant> participantDetails;

    @Enumerated(EnumType.STRING)
    @Column(name = "appointment_status", nullable = false)
    private AppointmentStatus appointmentStatus;

    private String meetingLink;
    private String meetingPlatform;
    private String location;

    @Column(columnDefinition = "text")
    private String adminNotes;

    @Column(columnDefinition = "text")
    private String userNotes;

    private String rejectionReason;
    private String cancellationReason;
    private UUID approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime cancelledAt;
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