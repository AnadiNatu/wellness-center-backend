package com.demo.wellness_center.adapter.web.controller;


import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.dto.AppointmentDto;
import com.demo.wellness_center.adapter.web.dto.ReviewDto;
import com.demo.wellness_center.adapter.web.service.ActivityLogService;
import com.demo.wellness_center.adapter.web.service.CrmService;
import com.demo.wellness_center.domain.enums.Scope;
import com.demo.wellness_center.domain.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminInsightsController {

    private final CrmService crm;
    private final ActivityLogService logs;

    // ---------- dashboard ----------

    @GetMapping("/dashboard")
    public ActivityLogDto.DashboardResponse dashboard(@RequestParam(defaultValue = "false") boolean refresh) {
        return crm.dashboard(refresh);
    }

    // ---------- CRM ----------

    @GetMapping("/crm/customers")
    public ActivityLogDto.PageResponse<ActivityLogDto.CustomerSummary> customers(@RequestParam(required = false) String q,
                                                                                 @RequestParam(defaultValue = "0") int page,
                                                                                 @RequestParam(defaultValue = "20") int size) {
        return crm.customers(q, page, size);
    }

    @GetMapping("/crm/customers/{id}")
    public ActivityLogDto.CustomerProfile customer(@PathVariable UUID id) {
        return crm.customer(id);
    }

    /** scope = ALL (default) | UPCOMING | PREVIOUS | PENDING */
    @GetMapping("/crm/customers/{id}/bookings")
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> customerBookings(@PathVariable UUID id,
                                                                                            @RequestParam(defaultValue = "ALL") Scope scope,
                                                                                            @RequestParam(defaultValue = "0") int page,
                                                                                            @RequestParam(defaultValue = "20") int size) {
        return crm.customerBookings(id, scope, page, size);
    }

    @GetMapping("/crm/customers/{id}/reviews")
    public List<ReviewDto.ReviewResponse> customerReviews(@PathVariable UUID id,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return crm.customerReviews(id, page, size);
    }

    @GetMapping("/crm/customers/{id}/activity")
    public List<ActivityLogDto.ActivityLogResponse> customerActivity(@PathVariable UUID id,
                                                                     @RequestParam(defaultValue = "0") int page,
                                                                     @RequestParam(defaultValue = "20") int size) {
        return crm.customerActivity(id, page, size);
    }

    @GetMapping("/crm/segments")
    public Map<String, Long> segments() {
        return crm.segments();
    }

    /** Approval queue and upcoming / previous lists across all customers (or one, with userId). */
    @GetMapping("/crm/appointments")
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> appointments(@RequestParam(defaultValue = "PENDING") Scope scope,
                                                                                        @RequestParam(required = false) UUID userId,
                                                                                        @RequestParam(defaultValue = "0") int page,
                                                                                        @RequestParam(defaultValue = "20") int size) {
        return crm.appointmentQueue(scope, userId, page, size);
    }

    @GetMapping("/crm/reports")
    public ActivityLogDto.ReportResponse reports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return crm.report(from, to);
    }

    // ---------- activity logs ----------

    @GetMapping("/activity-logs")
    public List<ActivityLogDto.ActivityLogResponse> activityLogs(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return logs.search(userId, role, module, entityType, entityId, from, to, page, size);
    }

}