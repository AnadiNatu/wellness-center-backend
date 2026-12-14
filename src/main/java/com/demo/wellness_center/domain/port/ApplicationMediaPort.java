package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.domain.enums.MediaSection;
import com.demo.wellness_center.domain.models.ApplicationMedia;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationMediaPort {

    ApplicationMedia save(ApplicationMedia media);
    Optional<ApplicationMedia> findById(UUID id);
    void deleteById(UUID id);
    List<ApplicationMedia> findActiveBySection(MediaSection section);
    List<ApplicationMedia> findFeaturedActive();
    List<ApplicationMedia> search(MediaSection section, Boolean active, int page, int size);

    /** Atomic: all orders change or none. */
    void updateDisplayOrders(Map<UUID, Integer> orders);
}