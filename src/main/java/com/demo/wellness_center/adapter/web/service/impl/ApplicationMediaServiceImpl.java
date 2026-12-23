package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.ApplicationMediaDto;
import com.demo.wellness_center.adapter.web.service.ApplicationMediaService;
import com.demo.wellness_center.domain.enums.MediaSection;
import com.demo.wellness_center.domain.enums.MediaType;
import com.demo.wellness_center.domain.models.ApplicationMedia;
import com.demo.wellness_center.domain.port.ApplicationMediaPort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.CloudinaryService;
import com.demo.wellness_center.infra.JsonCache;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApplicationMediaServiceImpl implements ApplicationMediaService {

    private static final String FEATURED_KEY = "cache:media:featured";

    private final ApplicationMediaPort port;
    private final CloudinaryService cloudinary;
    private final JsonCache cache;

    // ================= public (cached) =================

    @Override
    public List<ApplicationMediaDto.MediaResponse> listPublic(String section) {
        MediaSection s = parse(section);
        return cache.list(key(s), new TypeReference<List<ApplicationMediaDto.MediaResponse>>() {},
                () -> port.findActiveBySection(s).stream().map(m -> ApplicationMediaDto.MediaResponse.from(m, false)).toList());
    }

    @Override
    public List<ApplicationMediaDto.MediaResponse> listFeatured() {
        return cache.list(FEATURED_KEY, new TypeReference<List<ApplicationMediaDto.MediaResponse>>() {},
                () -> port.findFeaturedActive().stream().map(m -> ApplicationMediaDto.MediaResponse.from(m, false)).toList());
    }

    // ================= admin =================

    @Override
    public List<ApplicationMediaDto.MediaResponse> listAdmin(MediaSection section, Boolean active, int page, int size) {
        return port.search(section, active, page, size).stream().map(m -> ApplicationMediaDto.MediaResponse.from(m, true)).toList();
    }

    @Override
    public ApplicationMediaDto.MediaResponse getAdmin(UUID id) {
        return ApplicationMediaDto.MediaResponse.from(find(id), true);
    }

    @Override
    public ApplicationMediaDto.MediaResponse upload(MultipartFile file, ApplicationMediaDto.MediaUpdateRequest info, UUID adminId) {
        if (info.title() == null || info.title().isBlank()) throw new GlobalExceptionHandler.InvalidOperationException("Title is required");
        if (info.section() == null) throw new GlobalExceptionHandler.InvalidOperationException("Section is required");

        CloudinaryService.Uploaded up = cloudinary.upload(file, cloudinary.applicationFolder(info.section().name()));
        ApplicationMedia m = new ApplicationMedia();
        apply(m, info);
        m.setMediaUrl(up.url());
        m.setPublicId(up.publicId());
        m.setMediaType(MediaType.IMAGE);
        m.setUploadedBy(adminId);
        try {
            m = port.save(m);
        } catch (RuntimeException e) {
            cloudinary.deleteQuietly(up.publicId());
            throw e;
        }
        evictAll();
        return ApplicationMediaDto.MediaResponse.from(m, true);
    }

    @Override
    public ApplicationMediaDto.MediaResponse updateInfo(UUID id, ApplicationMediaDto.MediaUpdateRequest r) {
        ApplicationMedia m = find(id);
        apply(m, r);
        m = port.save(m);
        evictAll();
        return ApplicationMediaDto.MediaResponse.from(m, true);
    }

    @Override
    public ApplicationMediaDto.MediaResponse setActive(UUID id, boolean active) {
        ApplicationMedia m = find(id);
        m.setActive(active);
        m = port.save(m);
        evictAll();
        return ApplicationMediaDto.MediaResponse.from(m, true);
    }

    @Override
    public ApplicationMediaDto.MediaResponse replace(UUID id, MultipartFile file) {
        ApplicationMedia m = find(id);
        CloudinaryService.Uploaded up = cloudinary.upload(file, cloudinary.applicationFolder(m.getSection().name()));
        String oldPublicId = m.getPublicId();
        m.setMediaUrl(up.url());
        m.setPublicId(up.publicId());
        try {
            m = port.save(m);
        } catch (RuntimeException e) {
            cloudinary.deleteQuietly(up.publicId());
            throw e;
        }
        evictAll();
        cloudinary.deleteQuietly(oldPublicId);
        return ApplicationMediaDto.MediaResponse.from(m, true);
    }

    @Override
    public void reorder(ApplicationMediaDto.ReorderRequest r) {
        Map<UUID, Integer> orders = r.items().stream()
                .collect(Collectors.toMap(ApplicationMediaDto.ReorderItem::id, ApplicationMediaDto.ReorderItem::displayOrder, (a, b) -> b));
        port.updateDisplayOrders(orders);
        evictAll();
    }

    public void delete(UUID id) {
        ApplicationMedia m = find(id);
        port.deleteById(id);
        evictAll();
        cloudinary.deleteQuietly(m.getPublicId());
    }

    // ================= helpers =================

    private ApplicationMedia find(UUID id) {
        return port.findById(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Media not found"));
    }

    private void apply(ApplicationMedia m, ApplicationMediaDto.MediaUpdateRequest r) {
        m.setTitle(r.title().trim());
        m.setDescription(r.description());
        m.setAltText(r.altText());
        if (r.section() != null) m.setSection(r.section());   // metadata only: the Cloudinary folder does not move
        if (r.displayOrder() != null) m.setDisplayOrder(r.displayOrder());
        if (r.isActive() != null) m.setActive(r.isActive());
        if (r.isFeatured() != null) m.setFeatured(r.isFeatured());
    }

    private MediaSection parse(String section) {
        try {
            return MediaSection.valueOf(section.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new GlobalExceptionHandler.InvalidOperationException("Unknown media section. Use home, about, gallery, services or testimonials");
        }
    }


    public String key(MediaSection s) {
        return "cache:media:" + s.name();
    }

    private void evictAll() {
        List<String> keys = new ArrayList<>(Arrays.stream(MediaSection.values()).map(this::key).toList());
        keys.add(FEATURED_KEY);
        cache.evict(keys);
    }

}