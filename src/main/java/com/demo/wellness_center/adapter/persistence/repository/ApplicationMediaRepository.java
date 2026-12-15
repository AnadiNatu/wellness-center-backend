package com.demo.wellness_center.adapter.persistence.repository;

import com.demo.wellness_center.adapter.persistence.entity.ApplicationMediaEntity;
import com.demo.wellness_center.domain.enums.MediaSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ApplicationMediaRepository  extends JpaRepository<ApplicationMediaEntity, UUID>, JpaSpecificationExecutor<ApplicationMediaEntity> {

    @Query("select m from ApplicationMediaEntity m where m.section = :section and m.isActive = true "
            + "order by m.displayOrder asc, m.createdAt desc")
    List<ApplicationMediaEntity> findActiveBySection(@Param("section") MediaSection section);

    @Query("select m from ApplicationMediaEntity m where m.isActive = true and m.isFeatured = true "
            + "order by m.displayOrder asc, m.createdAt desc")
    List<ApplicationMediaEntity> findFeaturedActive();
}