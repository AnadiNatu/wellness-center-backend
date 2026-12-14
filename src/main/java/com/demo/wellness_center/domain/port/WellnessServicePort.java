package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.domain.models.WellnessService;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WellnessServicePort {
    WellnessService save(WellnessService service);
    Optional<WellnessService> findById(UUID id);
    boolean existsBySlug(String slug);
    List<WellnessService> findAll(int page, int size);
    List<WellnessService> findActive();
    List<WellnessService> findFeatured();
    List<WellnessService> findAllByIds(Collection<UUID> ids);
    void deleteById(UUID id);
}