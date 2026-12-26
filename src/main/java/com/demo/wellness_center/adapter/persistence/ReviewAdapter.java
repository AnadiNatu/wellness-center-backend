package com.demo.wellness_center.adapter.persistence;

import com.demo.wellness_center.adapter.persistence.entity.ReviewEntity;
import com.demo.wellness_center.adapter.persistence.mapper.ReviewMapper;
import com.demo.wellness_center.adapter.persistence.repository.ReviewRepository;
import com.demo.wellness_center.domain.models.Review;
import com.demo.wellness_center.domain.port.ReviewPort;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReviewAdapter implements ReviewPort {

    private final ReviewRepository repo;
    private final ReviewMapper mapper;

    @Override
    public Review save(Review r) {
        return mapper.toDomain(repo.save(mapper.toEntity(r)));
    }

    @Override
    public Optional<Review> findById(UUID id) {
        return repo.findById(id).map(e -> mapper.toDomain(e));
    }

    @Override
    public boolean existsByAppointmentId(UUID appointmentId) {
        return repo.existsByAppointmentId(appointmentId);
    }

    @Override
    public List<Review> search(UUID serviceId, Boolean approved, Boolean visible, int page, int size) {
        Specification<ReviewEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (serviceId != null) p.add(cb.equal(root.get("serviceId"), serviceId));
            if (approved != null) p.add(cb.equal(root.get("isApproved"), approved));
            if (visible != null) p.add(cb.equal(root.get("isVisible"), visible));
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(e -> mapper.toDomain(e)).getContent();
    }

    @Override
    public List<Review> findByUser(UUID userId, int page, int size) {
        return repo.findByUserId(userId, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(e -> mapper.toDomain(e)).getContent();
    }

    @Override
    public List<Review> findFeatured(int limit) {
        return repo.findFeatured(PageRequest.of(0, limit)).stream().map(e -> mapper.toDomain(e)).toList();
    }
}