package com.demo.wellness_center.adapter.persistence.repository;

import com.demo.wellness_center.adapter.persistence.entity.ActivityLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface ActivityLogRepository extends JpaRepository<ActivityLogEntity, UUID>, JpaSpecificationExecutor<ActivityLogEntity> { }