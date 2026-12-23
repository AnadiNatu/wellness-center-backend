package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.WellnessDto;
import com.demo.wellness_center.adapter.web.service.AppointmentService;
import com.demo.wellness_center.adapter.web.service.WellnessServiceService;
import com.demo.wellness_center.domain.models.Slot;
import com.demo.wellness_center.domain.models.WellnessService;
import com.demo.wellness_center.domain.port.AppointmentPort;
import com.demo.wellness_center.domain.port.WellnessServicePort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.CloudinaryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class WellnessServiceServiceImpl implements WellnessServiceService
{
    private static final String ACTIVE_KEY = "cache:services:active";
    private static final String FEATURED_KEY = "cache:services:featured";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final WellnessServicePort port;
    private final CloudinaryService cloudinary;
    private final AppointmentPort appointmentPort;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    // ================= public (cached, never shows meeting links) =================

    @Override
    public List<WellnessDto.ServiceResponse> listPublic() {
        return cached(ACTIVE_KEY, () -> port.findActive().stream().map(s -> WellnessDto.ServiceResponse.from(s, false)).toList());
    }

    @Override
    public List<WellnessDto.ServiceResponse> listFeatured() {
        return cached(FEATURED_KEY, () -> port.findFeatured().stream().map(s -> WellnessDto.ServiceResponse.from(s, false)).toList());
    }

    @Override
    public WellnessDto.ServiceResponse getPublic(UUID id) {
        WellnessService s = find(id);
        if (!Boolean.TRUE.equals(s.getActive())) throw new GlobalExceptionHandler.ResourceNotFoundException("Service not found");
        return WellnessDto.ServiceResponse.from(s, false);
    }

    // ================= admin =================

    @Override
    public List<WellnessDto.ServiceResponse> listAdmin(int page, int size) {
        return port.findAll(page, size).stream().map(s -> WellnessDto.ServiceResponse.from(s, true)).toList();
    }

    @Override
    public WellnessDto.ServiceResponse getAdmin(UUID id) {
        return WellnessDto.ServiceResponse.from(find(id), true);
    }

    @Override
    public WellnessDto.ServiceResponse create(WellnessDto.ServiceRequest r, UUID adminId) {
        WellnessService s = new WellnessService();
        apply(s, r);
        s.setSlug(uniqueSlug(r.serviceName()));
        s.setCreatedBy(adminId);
        s = port.save(s);
        evict();
        return WellnessDto.ServiceResponse.from(s, true);
    }

    @Override
    public WellnessDto.ServiceResponse update(UUID id, WellnessDto.ServiceRequest r) {
        WellnessService s = find(id);
        boolean deactivating = Boolean.FALSE.equals(r.isActive()) && Boolean.TRUE.equals(s.getActive());
        if (deactivating && appointmentPort.existsOpenForService(id)) {
            throw new GlobalExceptionHandler.InvalidOperationException("Cannot deactivate: service has pending or approved appointments");
        }
        apply(s, r);
        s = port.save(s);
        evict();
        return WellnessDto.ServiceResponse.from(s, true);
    }

    @Override
    public WellnessDto.ServiceResponse setActive(UUID id, boolean active) {
        WellnessService s = find(id);
        if (!active && appointmentPort.existsOpenForService(id)) {
            throw new GlobalExceptionHandler.InvalidOperationException("Cannot deactivate: service has pending or approved appointments");
        }
        s.setActive(active);
        s = port.save(s);
        evict();
        return WellnessDto.ServiceResponse.from(s, true);
    }

    public void delete(UUID id) {
        WellnessService s = find(id);
        if (appointmentPort.existsAnyForService(id)) {
            throw new GlobalExceptionHandler.InvalidOperationException("Cannot delete: service has appointments. Deactivate it instead");
        }
        port.deleteById(id);
        evict();
        cloudinary.deleteQuietly(s.getServiceImagePublicId());
    }

    // Order: upload new -> save DB -> delete old, so a failure never leaves the service without an image.
    @Override
    public WellnessDto.ServiceResponse updateImage(UUID id, MultipartFile file) {
        WellnessService s = find(id);
        CloudinaryService.Uploaded up = cloudinary.upload(file, cloudinary.applicationFolder("services"));
        String oldPublicId = s.getServiceImagePublicId();
        s.setServiceImageUrl(up.url());
        s.setServiceImagePublicId(up.publicId());
        try {
            s = port.save(s);
        } catch (RuntimeException e) {
            cloudinary.deleteQuietly(up.publicId());
            throw e;
        }
        evict();
        cloudinary.deleteQuietly(oldPublicId);
        return WellnessDto.ServiceResponse.from(s, true);
    }

//    // ================= appointment checks =================
//    // Phase 5: no appointments exist yet. Phase 6 replaces these two with AppointmentPort queries.
//
//    private boolean hasOpenAppointments(UUID serviceId) {
//        return false;
//    }
//
//    private boolean hasAnyAppointments(UUID serviceId) {
//        return false;
//    }

    // ================= helpers =================

    private WellnessService find(UUID id) {
        return port.findById(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Service not found"));
    }

    private void apply(WellnessService s, WellnessDto.ServiceRequest r) {
        s.setServiceName(r.serviceName().trim());
        s.setShortDescription(r.shortDescription());
        s.setDescription(r.description());
        s.setBenefits(r.benefits());
        s.setDurationMinutes(r.durationMinutes());
        s.setPrice(r.price());
        if (r.currency() != null && !r.currency().isBlank()) s.setCurrency(r.currency().trim().toUpperCase());
        s.setServiceType(r.serviceType());
        if (r.difficultyLevel() != null) s.setDifficultyLevel(r.difficultyLevel());
        s.setMaxParticipants(r.maxParticipants());
        if (r.isActive() != null) s.setActive(r.isActive());
        if (r.isFeatured() != null) s.setFeatured(r.isFeatured());
        if (r.displayOrder() != null) s.setDisplayOrder(r.displayOrder());
        if (r.availabilitySlots() != null) s.setAvailabilitySlots(toSlots(r.availabilitySlots()));
    }

    private List<Slot> toSlots(List<WellnessDto.SlotDto> dtos) {
        return dtos.stream().map(d -> {
            try {
                DayOfWeek day = DayOfWeek.valueOf(d.dayOfWeek().trim().toUpperCase());
                LocalTime time = LocalTime.parse(d.startTime().trim());
                Slot slot = new Slot();
                slot.setDayOfWeek(day.name());
                slot.setStartTime(time.toString()); // normalized "HH:mm"
                slot.setLocation(d.location());
                slot.setMeetingPlatform(d.meetingPlatform());
                slot.setMeetingLink(d.meetingLink());
                return slot;
            } catch (RuntimeException e) {
                throw new GlobalExceptionHandler.InvalidOperationException("Invalid slot: dayOfWeek must be MONDAY-SUNDAY and startTime like 07:00");
            }
        }).toList();
    }

    private String uniqueSlug(String name) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "service";
        String slug = base;
        int n = 2;
        while (port.existsBySlug(slug)) {
            slug = base + "-" + n++;
        }
        return slug;
    }

    // ================= Redis (failures fall back to the database) =================

    private List<WellnessDto.ServiceResponse> cached(String key, Supplier<List<WellnessDto.ServiceResponse>> loader) {
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) {
                return mapper.readValue(json, new TypeReference<List<WellnessDto.ServiceResponse>>() {});
            }
        } catch (Exception e) {
            log.warn("Cache read failed for {}: {}", key, e.getMessage());
        }
        List<WellnessDto.ServiceResponse> data = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(data), TTL);
        } catch (Exception e) {
            log.warn("Cache write failed for {}: {}", key, e.getMessage());
        }
        return data;
    }

    private void evict() {
        try {
            redis.delete(List.of(ACTIVE_KEY, FEATURED_KEY));
        } catch (Exception e) {
            log.warn("Cache eviction failed (entries expire in {} min): {}", TTL.toMinutes(), e.getMessage());
        }
    }
}