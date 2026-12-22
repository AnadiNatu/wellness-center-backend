package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.AppointmentDto;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.models.Appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface AppointmentService {

    public List<AppointmentDto.SessionResponse> availableSessions(UUID serviceId, LocalDate from, LocalDate to);

    public void sendReminders();

    public AppointmentDto.AppointmentResponse updateNotes(UUID id, String notes);

    public AppointmentDto.AppointmentResponse updateMeetingLink(UUID id, AppointmentDto.MeetingLinkRequest r);

    public AppointmentDto.AppointmentResponse reschedule(UUID id, LocalDate date, LocalTime startTime);

    public AppointmentDto.AppointmentResponse complete(UUID id);

    public AppointmentDto.AppointmentResponse cancelAsAdmin(UUID id, String reason);

    public AppointmentDto.AppointmentResponse reject(UUID id, String reason);

    public List<AppointmentDto.AppointmentResponse> listAdmin(AppointmentStatus status, UUID serviceId, UUID userId, LocalDate date, String reference, int page, int size);

    public AppointmentDto.AppointmentResponse approve(UUID id, UUID adminId, String notes);

    public AppointmentDto.AppointmentResponse cancelOwn(UUID id, UUID userId, String reason);

    public AppointmentDto.AppointmentResponse getOne(UUID id, UUID userId, boolean admin);

    public List<AppointmentDto.AppointmentResponse> myBookings(UUID userId, AppointmentStatus status, int page, int size);

    public AppointmentDto.AppointmentResponse book(UUID userId, AppointmentDto.BookingRequest r);

//    boolean existsOpenForService(UUID serviceId);
//    boolean existsAnyForService(UUID serviceId);
//    List<Appointment> findApprovedOn(LocalDate date);
}
//    public AppointmentDto.AppointmentResponse updateMeetingLink(UUID id, AppointmentDto.MeetingLinkRequest r);

