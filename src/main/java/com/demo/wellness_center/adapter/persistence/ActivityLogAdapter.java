package com.demo.wellness_center.adapter.persistence;

import com.demo.wellness_center.adapter.persistence.entity.ActivityLogEntity;
import com.demo.wellness_center.adapter.persistence.mapper.ActivityLogMapper;
import com.demo.wellness_center.adapter.persistence.repository.ActivityLogRepository;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;
import com.demo.wellness_center.domain.port.ActivityLogPort;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ActivityLogAdapter implements ActivityLogPort {

    private final ActivityLogRepository repo;
    private final ActivityLogMapper mapper;

    @Override
    public ActivityLog save(ActivityLog log) {
        return mapper.toDomain(repo.save(mapper.toEntity(log)));
    }

    @Override
    public List<ActivityLog> search(UUID userId, UserRole role, String module, String entityType, UUID entityId,
                                    LocalDateTime from, LocalDateTime to, int page, int size) {
        Specification<ActivityLogEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (userId != null) p.add(cb.equal(root.get("userId"), userId));
            if (role != null) p.add(cb.equal(root.get("userRole"), role));
            if (module != null) p.add(cb.equal(root.get("module"), module));
            if (entityType != null) p.add(cb.equal(root.get("entityType"), entityType));
            if (entityId != null) p.add(cb.equal(root.get("entityId"), entityId));
            if (from != null) p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), from));
            if (to != null) p.add(cb.lessThan(root.<LocalDateTime>get("createdAt"), to));
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(e -> mapper.toDomain(e)).getContent();
    }

}
