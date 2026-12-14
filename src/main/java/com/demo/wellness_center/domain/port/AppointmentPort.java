package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.models.Appointment;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentPort {
    Appointment save(Appointment appointment);
    Optional<Appointment> findById(UUID id);

    /** Row lock for state changes. Must be called inside a transaction. */
    Optional<Appointment> findByIdForUpdate(UUID id);

    boolean existsByBookingReference(String bookingReference);

    /** Serializes all bookings of one session until the surrounding transaction ends. */
    void lockSession(UUID sessionGroupId);

    /** Seats held by PENDING + APPROVED bookings of the session. */
    int reservedSeats(UUID sessionGroupId);

    Map<UUID, Integer> reservedBySession(UUID serviceId, LocalDate from, LocalDate to);

    List<Appointment> search(AppointmentStatus status, UUID serviceId, UUID userId, LocalDate date,
                             String bookingReference, int page, int size);

    boolean existsOpenForService(UUID serviceId);
    boolean existsAnyForService(UUID serviceId);
    List<Appointment> findApprovedOn(LocalDate date);
}