package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;
import com.demo.wellness_center.domain.models.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ActivityLogDto {

    public record ContactRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @Size(max = 30) String phoneNumber,
            @NotBlank @Size(max = 150) String subject,
            @NotBlank @Size(max = 3000) String message,
            @Size(max = 50) String category) {}

    // ---------- admin: pages, dashboard, CRM, reports, activity logs ----------

    public record PageResponse<T>(List<T> items, long total, int page, int size) {}

    public record DashboardResponse(
            long totalCustomers, long newCustomersLast7Days, long activeServices,
            long pendingApprovals, long upcomingAppointments,
            long todaySessions, long todayParticipants,
            Map<AppointmentStatus, Long> appointmentsByStatus,
            long pendingReviews, long approvedReviews, double averageRating,
            LocalDateTime generatedAt) {}

    public record CustomerSummary(
            UUID id, String firstName, String lastName, String email, String phoneNumber, String countryCode,
            String profilePhotoUrl, Boolean emailVerified, Boolean phoneVerified, Boolean isActive,
            Boolean isApproved, Boolean isBookingEnabled, Boolean isNotificationEnabled,
            LocalDateTime createdAt, LocalDateTime lastLoginAt,
            long totalBookings, long completedBookings, LocalDate lastBookingDate, String segment) {

        public static CustomerSummary of(User u, CrmStatDto.CustomerStat s, String segment) {
            return new CustomerSummary(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(),
                    u.getPhoneNumber(), u.getCountryCode(), u.getProfilePhotoUrl(), u.getEmailVerified(),
                    u.getPhoneVerified(), u.getActive(), u.getApproved(), u.getBookingEnabled(),
                    u.getNotificationEnabled(), u.getCreatedAt(), u.getLastLoginAt(),
                    s == null ? 0 : s.bookings(), s == null ? 0 : s.completed(),
                    s == null ? null : s.lastBookingDate(), segment);
        }
    }

    public record CustomerProfile(
            AuthDto.UserResponse user, long totalBookings, long completedBookings, LocalDate lastBookingDate,
            String segment, long upcomingAppointments, long pendingAppointments) {}

    public record ServicePopularity(UUID serviceId, String serviceName, long bookings, long seats) {}

    public record DayCountDto(LocalDate date, long bookings) {}

    public record ServiceRatingDto(UUID serviceId, String serviceName, long reviews, double averageRating) {}

    public record ReviewAnalytics(
            long approvedReviews, double averageRating, Map<Integer, Long> ratingDistribution,
            long pending, long rejected, long hidden, List<ServiceRatingDto> byService) {}

    public record ReportResponse(
            LocalDate from, LocalDate to, long totalAppointments,
            Map<AppointmentStatus, Long> byStatus, long cancelled, double cancellationRatePercent,
            long totalSeatsBooked, List<ServicePopularity> servicePopularity,
            List<DayCountDto> bookingsPerDay, ReviewAnalytics reviews) {}

    public record ActivityLogResponse(
            UUID id, UUID userId, UserRole userRole, String action, String module, String description,
            String entityType, UUID entityId, String ipAddress, String userAgent, String traceId,
            LocalDateTime createdAt) {

        public static ActivityLogResponse from(ActivityLog l) {
            return new ActivityLogResponse(l.getId(), l.getUserId(), l.getUserRole(), l.getAction(),
                    l.getModule(), l.getDescription(), l.getEntityType(), l.getEntityId(), l.getIpAddress(),
                    l.getUserAgent(), l.getTraceId(), l.getCreatedAt());
        }
    }
}