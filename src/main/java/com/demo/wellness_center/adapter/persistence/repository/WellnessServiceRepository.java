package com.demo.wellness_center.adapter.persistence.repository;

import com.demo.wellness_center.adapter.persistence.entity.WellnessServiceEntity;
import com.demo.wellness_center.domain.models.WellnessService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WellnessServiceRepository extends JpaRepository<WellnessServiceEntity , UUID> {
    boolean existsBySlug(String slug);

    @Query("select s from WellnessServiceEntity s where s.isActive = true order by s.displayOrder asc, s.serviceName asc")
    List<WellnessServiceEntity> findActive();

    @Query("select s from WellnessServiceEntity s where s.isActive = true and s.isFeatured = true order by s.displayOrder asc, s.serviceName asc")
    List<WellnessServiceEntity> findFeatured();
}