package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.enums.MediaSection;
import com.demo.wellness_center.domain.enums.MediaType;
import com.demo.wellness_center.domain.models.ApplicationMedia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ApplicationMediaDto {

    public record MediaUpdateRequest(
            @NotBlank String title, String description, String altText, MediaSection section,
            Integer displayOrder, Boolean isActive, Boolean isFeatured) {}

    public record ReorderItem(@NotNull UUID id, @NotNull Integer displayOrder) {}

    public record ReorderRequest(@NotEmpty @Valid List<ReorderItem> items) {}

    public record MediaResponse(
            UUID id, String title, String description, String mediaUrl, MediaType mediaType,
            MediaSection section, String altText, Integer displayOrder, Boolean isActive,
            Boolean isFeatured, UUID uploadedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {

        public static MediaResponse from(ApplicationMedia m, boolean admin) {
            return new MediaResponse(m.getId(), m.getTitle(), m.getDescription(), m.getMediaUrl(),
                    m.getMediaType(), m.getSection(), m.getAltText(), m.getDisplayOrder(), m.getActive(),
                    m.getFeatured(), admin ? m.getUploadedBy() : null, m.getCreatedAt(), m.getUpdatedAt());
        }
    }

}