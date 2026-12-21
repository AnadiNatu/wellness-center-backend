package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.enums.DifficultyLevel;
import com.demo.wellness_center.domain.enums.ServiceType;
import com.demo.wellness_center.domain.models.WellnessService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class WellnessDto {
    public record SlotDto(
            @NotBlank String dayOfWeek,   // MONDAY..SUNDAY
            @NotBlank String startTime,   // HH:mm
            String location, String meetingPlatform, String meetingLink) {}

    public record ServiceRequest(
            @NotBlank
            String serviceName,

            String shortDescription,
            String description,
            String benefits,

            @NotNull
            @Min(1)
            Integer durationMinutes,

            @NotNull
            @DecimalMin("0.0")
            BigDecimal price,

            String currency,

            @NotNull
            ServiceType serviceType,

            DifficultyLevel difficultyLevel,

            @NotNull @Min(1) Integer maxParticipants,
            Boolean isActive,

            Boolean isFeatured,
            Integer displayOrder,

            @Valid
            List<SlotDto> availabilitySlots) {}

    public record ServiceResponse(
            UUID id,
            String serviceName,
            String slug,
            String shortDescription,
            String description,
            String benefits,
            Integer durationMinutes,
            BigDecimal price,
            String currency,
            ServiceType serviceType,
            DifficultyLevel difficultyLevel,
            String serviceImageUrl,
            Integer maxParticipants, Boolean isActive, Boolean isFeatured, Integer displayOrder,

            List<SlotDto> availabilitySlots,
            UUID createdBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static ServiceResponse from(WellnessService s, boolean admin) {
            List<SlotDto> slots = s.getAvailabilitySlots() == null ? List.of()
                    : s.getAvailabilitySlots().stream()
                      .map(x -> new SlotDto(x.getDayOfWeek(), x.getStartTime(), x.getLocation(),
                              x.getMeetingPlatform(), admin ? x.getMeetingLink() : null))
                      .toList();
            return new ServiceResponse(s.getId(), s.getServiceName(), s.getSlug(), s.getShortDescription(),
                    s.getDescription(), s.getBenefits(), s.getDurationMinutes(), s.getPrice(), s.getCurrency(),
                    s.getServiceType(), s.getDifficultyLevel(), s.getServiceImageUrl(), s.getMaxParticipants(),
                    s.getActive(), s.getFeatured(), s.getDisplayOrder(), slots,
                    admin ? s.getCreatedBy() : null, s.getCreatedAt(), s.getUpdatedAt());
        }
}
}