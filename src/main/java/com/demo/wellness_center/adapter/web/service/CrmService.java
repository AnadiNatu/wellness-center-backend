package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.dto.AppointmentDto;
import com.demo.wellness_center.adapter.web.dto.ReviewDto;
import com.demo.wellness_center.domain.enums.Scope;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CrmService {

    public ActivityLogDto.DashboardResponse dashboard(boolean refresh);
//    private ActivityLogDto.DashboardResponse buildDashboard();
public ActivityLogDto.PageResponse<ActivityLogDto.CustomerSummary> customers(String query, int page, int size);
    public ActivityLogDto.CustomerProfile customer(UUID id);
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> customerBookings(UUID id, Scope scope, int page, int size);
    public List<ReviewDto.ReviewResponse> customerReviews(UUID id, int page, int size);
    public List<ActivityLogDto.ActivityLogResponse> customerActivity(UUID id, int page, int size);
    public ActivityLogDto.PageResponse<AppointmentDto.AppointmentResponse> appointmentQueue(Scope scope, UUID userId, int page, int size);
    public Map<String, Long> segments();
    public ActivityLogDto.ReportResponse report(LocalDate from, LocalDate to);

}