package com.demo.wellness_center.adapter.persistence;

import com.demo.wellness_center.adapter.persistence.entity.WellnessServiceEntity;
import com.demo.wellness_center.adapter.persistence.mapper.WellnessServiceMapper;
import com.demo.wellness_center.adapter.persistence.repository.WellnessServiceRepository;
import com.demo.wellness_center.domain.models.WellnessService;
import com.demo.wellness_center.domain.port.WellnessServicePort;
import lombok.RequiredArgsConstructor;
import org.apache.catalina.mapper.Mapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WellnessServiceAdapter implements WellnessServicePort {

    private final WellnessServiceRepository repo;
    private final WellnessServiceMapper wellnessMapper;

    @Override
    public WellnessService save(WellnessService s) {

        WellnessServiceEntity entity = wellnessMapper.toEntity(s);

        WellnessServiceEntity savedEntity = repo.save(entity);

        return wellnessMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<WellnessService> findById(UUID id) {
        return repo.findById(id)
                .map(wellnessMapper::toDomain);
    }

    @Override
    public boolean existsBySlug(String slug) {
        return repo.existsBySlug(slug);
    }

    @Override
    public List<WellnessService> findAll(int page, int size) {
        Sort sort = Sort.by("displayOrder").ascending().and(Sort.by("createdAt").descending());
        return repo.findAll(PageRequest.of(page, size, sort)).map(wellnessMapper::toDomain).getContent();
    }

    @Override
    public List<WellnessService> findActive() {
        return repo.findActive().stream().map(wellnessMapper::toDomain).toList();
    }

    @Override
    public List<WellnessService> findAllByIds(Collection<UUID> ids) {
        return repo.findAllById(ids).stream().map(wellnessMapper::toDomain).toList();
    }

    @Override
    public List<WellnessService> findFeatured() {
        return repo.findFeatured().stream().map(wellnessMapper::toDomain).toList();
    }

    @Override
    public void deleteById(UUID id) {
        repo.deleteById(id);
    }
}