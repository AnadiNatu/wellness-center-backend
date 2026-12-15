package com.demo.wellness_center.adapter.persistence.repository;

import com.demo.wellness_center.adapter.persistence.entity.AppointmentEntity;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<AppointmentEntity, UUID>, JpaSpecificationExecutor<AppointmentEntity> {

    boolean existsByBookingReference(String bookingReference);

    boolean existsByServiceId(UUID serviceId);

    boolean existsByServiceIdAndAppointmentStatusIn(UUID serviceId, Collection<AppointmentStatus> statuses);

    List<AppointmentEntity> findByAppointmentDateAndAppointmentStatus(LocalDate date, AppointmentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AppointmentEntity a where a.id = :id")
    Optional<AppointmentEntity> findForUpdate(@Param("id") UUID id);

    // Transaction-scoped advisory lock: released automatically on commit/rollback.
    @Query(value = "select 1 from (select pg_advisory_xact_lock(:key)) as t", nativeQuery = true)
    Integer lockSession(@Param("key") long key);

    @Query("select coalesce(sum(a.numberOfParticipants), 0L) from AppointmentEntity a "
            + "where a.sessionGroupId = :gid and a.appointmentStatus in (:statuses)")
    Long reservedSeats(@Param("gid") UUID sessionGroupId, @Param("statuses") Collection<AppointmentStatus> statuses);

    @Query("select a.sessionGroupId, sum(a.numberOfParticipants) from AppointmentEntity a "
            + "where a.serviceId = :sid and a.appointmentDate between :fromDate and :toDate "
            + "and a.appointmentStatus in (:statuses) group by a.sessionGroupId")
    List<Object[]> reservedBySession(@Param("sid") UUID serviceId, @Param("fromDate") LocalDate from,
                                     @Param("toDate") LocalDate to,
                                     @Param("statuses") Collection<AppointmentStatus> statuses);

}