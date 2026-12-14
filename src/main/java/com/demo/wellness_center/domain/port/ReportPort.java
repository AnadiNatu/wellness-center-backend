package com.demo.wellness_center.domain.port;

import com.demo.wellness_center.adapter.web.dto.CrmStatDto;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.Scope;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.models.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ReportPort {
    // customers (users with role USER)
    List<User> searchCustomers(String query, int page, int size);
    long countCustomers(String query);
    long countCustomersSince(LocalDateTime since);

    /** Booking stats per customer. Rejected and cancelled bookings are not counted. ids == null means all. */
    List<CrmStatDto.CustomerStat> customerStats(Collection<UUID> ids);

    // appointments. userId == null means all customers.
    List<Appointment> appointments(UUID userId, Scope scope, int page, int size);
    long countAppointments(UUID userId, Scope scope);

    /** from / to are inclusive session dates; either may be null. */
    Map<AppointmentStatus, Long> countByStatus(LocalDate from, LocalDate to);

    /** PENDING + APPROVED + COMPLETED bookings per service, most booked first. */
    List<CrmStatDto.ServiceStat> servicePopularity(LocalDate from, LocalDate to);

    List<CrmStatDto.DayCount> bookingsPerDay(LocalDate from, LocalDate to);

    // reviews
    long countReviews(Boolean approved, Boolean visible);
    Map<Integer, Long> ratingDistribution();
    List<CrmStatDto.ServiceRating> serviceRatings();

    long countActiveServices();
}