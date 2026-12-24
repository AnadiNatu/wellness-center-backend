package com.demo.wellness_center.adapter.web.service.impl;


import com.demo.wellness_center.adapter.web.dto.*;
import com.demo.wellness_center.adapter.web.service.ActivityLogService;
import com.demo.wellness_center.adapter.web.service.CrmService;
import com.demo.wellness_center.adapter.web.service.ReviewService;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.Scope;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.models.User;
import com.demo.wellness_center.domain.models.WellnessService;
import com.demo.wellness_center.domain.port.AppointmentPort;
import com.demo.wellness_center.domain.port.ReportPort;
import com.demo.wellness_center.domain.port.UserPort;
import com.demo.wellness_center.domain.port.WellnessServicePort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.JsonCache;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CrmServiceImpl implements CrmService {

    private static final String DASHBOARD_KEY = "cache:admin:dashboard";
    private static final String SEGMENTS_KEY = "cache:admin:segments";
    private static final List<String> SEGMENTS = List.of("LOYAL", "ACTIVE", "LAPSED", "NEW_LEAD", "NEVER_BOOKED");
    private static final int MAX_SIZE = 100;

    private final ReportPort report;
    private final UserPort users;
    private final WellnessServicePort services;
    private final AppointmentPort appointments;
    private final ReviewService reviewService;
    private final ActivityLogService logs;
    private final JsonCache cache;

    // ================= dashboard (cached 2 minutes; refresh=true rebuilds it) =================

    public ActivityLogDto.DashboardResponse dashboard(boolean refresh) {
        if (refresh) cache.evict(List.of(DASHBOARD_KEY));
        return cache.get(DASHBOARD_KEY, new TypeReference<ActivityLogDto.DashboardResponse>() {}, Duration.ofMinutes(2), this::buildDashboard);
    }

    private ActivityLogDto.DashboardResponse buildDashboard() {
        List<Appointment> today = appointments.findApprovedOn(LocalDate.now());
        Map<Integer, Long> ratings = report.ratingDistribution();
        return new ActivityLogDto.DashboardResponse(
                report.countCustomers(null),
                report.countCustomersSince(LocalDateTime.now().minusDays(7)),
                report.countActiveServices(),
                report.countAppointments(null, Scope.PENDING),
                report.countAppointments(null, Scope.UPCOMING),
                today.size(),
                today.stream().mapToLong(Appointment::getNumberOfParticipants).sum(),
                fill(report.countByStatus(null, null)),
                report.countReviews(false, true),
                ratings.values().stream().mapToLong(Long::longValue).sum(),
                average(ratings),
                LocalDateTime.now());
    }

    // ================= customers =================

    public ActivityLogDto.PageResponse<ActivityLogDto.CustomerSummary> customers(String query, int page, int size) {
        int p = safePage(page), s = safeSize(size);
        List<User> list = report.searchCustomers(query, p, s);
        Map<UUID, CrmStatDto.CustomerStat> stats = report.customerStats(list.stream().map(User::getId).toList()).stream()
                .collect(Collectors.toMap(CrmStatDto.CustomerStat::userId, Function.identity()));
        List<ActivityLogDto.CustomerSummary> items = list.stream()
                .map(u -> ActivityLogDto.CustomerSummary.of(u, stats.get(u.getId()), segment(stats.get(u.getId()))))
                .toList();
        return new ActivityLogDto.PageResponse<>(items, report.countCustomers(query), p, s);
    }

    public ActivityLogDto.CustomerProfile customer(UUID id) {
        User u = requireCustomer(id);
        CrmStatDto.CustomerStat s = report.customerStats(Set.of(id)).stream().findFirst().orElse(null);
        return new ActivityLogDto.CustomerProfile(AuthDto.UserResponse.from(u),
                s == null ? 0 : s.bookings(), s == null ? 0 : s.completed(), s == null ? null : s.lastBookingDate(),
                segment(s), report.countAppointments(id, Scope.UPCOMING), report.countAppointments(id, Scope.PENDING));
    }

    /** Includes group participant names and the customer's contact details. */
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> customerBookings(UUID id, Scope scope, int page, int size) {
        requireCustomer(id);
        return appointmentPage(id, scope, page, size);
    }

    public List<ReviewDto.ReviewResponse> customerReviews(UUID id, int page, int size) {
        requireCustomer(id);
        return reviewService.mine(id, safePage(page), safeSize(size));
    }

    public List<ActivityLogDto.ActivityLogResponse> customerActivity(UUID id, int page, int size) {
        requireCustomer(id);
        return logs.search(id, null, null, null, null, null, null, page, size);
    }

    /** Cross-customer queue: pending approvals, upcoming or previous appointments. */
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> appointmentQueue(Scope scope, UUID userId, int page, int size) {
        return appointmentPage(userId, scope, page, size);
    }

    // ================= segments =================
    // LOYAL: 5+ completed. ACTIVE: booked in the last 90 days. LAPSED: booked before, not in 90 days.
    // NEW_LEAD: never booked, registered within 30 days. NEVER_BOOKED: never booked, older.

    public Map<String, Long> segments() {
        return cache.get(SEGMENTS_KEY, new TypeReference<Map<String, Long>>() {}, Duration.ofMinutes(5), () -> {
            Map<String, Long> out = new LinkedHashMap<>();
            SEGMENTS.forEach(n -> out.put(n, 0L));
            for (CrmStatDto.CustomerStat s : report.customerStats(null)) out.merge(segment(s), 1L, Long::sum);
            return out;
        });
    }

    private String segment(CrmStatDto.CustomerStat s) {
        if (s == null) return "NEVER_BOOKED";
        if (s.completed() >= 5) return "LOYAL";
        if (s.bookings() == 0) {
            return s.registeredAt().isAfter(LocalDateTime.now().minusDays(30)) ? "NEW_LEAD" : "NEVER_BOOKED";
        }
        return s.lastBookingDate() != null && !s.lastBookingDate().isBefore(LocalDate.now().minusDays(90))
                ? "ACTIVE" : "LAPSED";
    }

    // ================= reports =================

    /** Session-date based. Defaults to the last 30 days, max range 366 days. Review analytics are all-time. */
    public ActivityLogDto.ReportResponse report(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > 366) {
            throw new GlobalExceptionHandler.InvalidOperationException("Date range must be between 1 and 366 days");
        }

        Map<AppointmentStatus, Long> byStatus = fill(report.countByStatus(start, end));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long cancelled = byStatus.get(AppointmentStatus.CANCELLED);

        List<CrmStatDto.ServiceStat> stats = report.servicePopularity(start, end);
        Map<UUID, String> names = serviceNames(stats.stream().map(CrmStatDto.ServiceStat::serviceId).collect(Collectors.toSet()));
        List<ActivityLogDto.ServicePopularity> popularity = stats.stream()
                .map(s -> new ActivityLogDto.ServicePopularity(s.serviceId(), names.getOrDefault(s.serviceId(), "Deleted service"), s.bookings(), s.seats()))
                .toList();

        return new ActivityLogDto.ReportResponse(start, end, total, byStatus, cancelled,
                total == 0 ? 0 : round1(cancelled * 100.0 / total),
                stats.stream().mapToLong(CrmStatDto.ServiceStat::seats).sum(), popularity,
                report.bookingsPerDay(start, end).stream().map(d -> new ActivityLogDto.DayCountDto(d.date(), d.count())).toList(),
                reviewAnalytics());
    }

    private ActivityLogDto.ReviewAnalytics reviewAnalytics() {
        Map<Integer, Long> raw = report.ratingDistribution();
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int i = 1; i <= 5; i++) dist.put(i, raw.getOrDefault(i, 0L));

        List<CrmStatDto.ServiceRating> ratings = report.serviceRatings();
        Map<UUID, String> names = serviceNames(ratings.stream().map(CrmStatDto.ServiceRating::serviceId).collect(Collectors.toSet()));
        return new ActivityLogDto.ReviewAnalytics(
                dist.values().stream().mapToLong(Long::longValue).sum(), average(dist), dist,
                report.countReviews(false, true), report.countReviews(false, false), report.countReviews(true, false),
                ratings.stream().map(r -> new ActivityLogDto.ServiceRatingDto(r.serviceId(),
                        names.getOrDefault(r.serviceId(), "Deleted service"), r.reviews(), round1(r.average()))).toList());
    }

    // ================= helpers =================

    private User requireCustomer(UUID id) {
        return users.findById(id).filter(u -> u.getRole() == UserRole.USER)
                .orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Customer not found"));
    }

    private ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> appointmentPage(UUID userId, Scope scope, int page, int size) {
        int p = safePage(page), s = safeSize(size);
        return new ActivityLogDto.PageResponse<>(toResponses(report.appointments(userId, scope, p, s)),
                report.countAppointments(userId, scope), p, s);
    }

    // Two batch lookups for the whole page instead of two per row.
    private List<AppointmentDto.AppointmentResponse> toResponses(List<Appointment> list) {
        if (list.isEmpty()) return List.of();
        Map<UUID, String> names = serviceNames(list.stream().map(Appointment::getServiceId).collect(Collectors.toSet()));
        Map<UUID, User> customers = users.findAllByIds(list.stream().map(Appointment::getUserId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return list.stream()
                .map(a -> AppointmentDto.AppointmentResponse.of(a, names.get(a.getServiceId()), true, customers.get(a.getUserId())))
                .toList();
    }

    private Map<UUID, String> serviceNames(Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return services.findAllByIds(ids).stream()
                .collect(Collectors.toMap(WellnessService::getId, WellnessService::getServiceName));
    }

    private Map<AppointmentStatus, Long> fill(Map<AppointmentStatus, Long> raw) {
        Map<AppointmentStatus, Long> out = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus s : AppointmentStatus.values()) out.put(s, raw.getOrDefault(s, 0L));
        return out;
    }

    private double average(Map<Integer, Long> distribution) {
        long count = distribution.values().stream().mapToLong(Long::longValue).sum();
        if (count == 0) return 0;
        long sum = distribution.entrySet().stream().mapToLong(e -> e.getKey() * e.getValue()).sum();
        return round1((double) sum / count);
    }

    private double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private int safePage(int page) {
        return Math.max(0, Math.min(page, 100_000));
    }

    private int safeSize(int size) {
        return Math.max(1, Math.min(size, MAX_SIZE));
    }
}