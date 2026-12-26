package com.demo.wellness_center.adapter.persistence;

import com.demo.wellness_center.adapter.persistence.entity.ApplicationMediaEntity;
import com.demo.wellness_center.adapter.persistence.mapper.ApplicationMediaMapper;
import com.demo.wellness_center.adapter.persistence.repository.ApplicationMediaRepository;
import com.demo.wellness_center.domain.enums.MediaSection;
import com.demo.wellness_center.domain.models.ApplicationMedia;
import com.demo.wellness_center.domain.port.ApplicationMediaPort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ApplicationMediaAdapter implements ApplicationMediaPort {

    private final ApplicationMediaRepository repo;
    private final ApplicationMediaMapper applicationMapper;

    @Override
    public ApplicationMedia save(ApplicationMedia m) {

        ApplicationMediaEntity entity =
                applicationMapper.toEntity(m);

        ApplicationMediaEntity savedEntity =
                repo.save(entity);

        return applicationMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<ApplicationMedia> findById(UUID id) {
        return repo.findById(id).map(e -> applicationMapper.toDomain(e));
    }

    @Override
    public void deleteById(UUID id) {
        repo.deleteById(id);
    }

    @Override
    public List<ApplicationMedia> findActiveBySection(MediaSection section) {
        return repo.findActiveBySection(section).stream().map(e -> applicationMapper.toDomain(e)).toList();
    }

    @Override
    public List<ApplicationMedia> findFeaturedActive() {
        return repo.findFeaturedActive().stream().map(e -> applicationMapper.toDomain(e)).toList();
    }

    @Override
    public List<ApplicationMedia> search(MediaSection section, Boolean active, int page, int size) {
        Specification<ApplicationMediaEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (section != null) p.add(cb.equal(root.get("section"), section));
            if (active != null) p.add(cb.equal(root.get("isActive"), active));
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort sort = Sort.by(Sort.Order.asc("displayOrder"), Sort.Order.desc("createdAt"));
        return repo.findAll(spec, PageRequest.of(page, size, sort)).map(e -> applicationMapper.toDomain(e)).getContent();
    }

    @Override
    @Transactional
    public void updateDisplayOrders(Map<UUID, Integer> orders) {
        orders.forEach((id, order) -> {
            ApplicationMediaEntity e = repo.findById(id)
                    .orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Media not found: " + id));
            e.setDisplayOrder(order);   // saved by dirty checking at commit
        });
    }
}