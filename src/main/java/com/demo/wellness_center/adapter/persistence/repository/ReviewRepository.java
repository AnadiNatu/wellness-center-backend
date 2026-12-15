package com.demo.wellness_center.adapter.persistence.repository;

import com.demo.wellness_center.adapter.persistence.entity.ReviewEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<ReviewEntity, UUID>, JpaSpecificationExecutor<ReviewEntity> {

    boolean existsByAppointmentId(UUID appointmentId);

    Page<ReviewEntity> findByUserId(UUID userId, Pageable pageable);

    @Query("select r from ReviewEntity r where r.isApproved = true and r.isVisible = true and r.rating >= 4 "
            + "order by r.rating desc, r.createdAt desc")
    List<ReviewEntity> findFeatured(Pageable pageable);
}