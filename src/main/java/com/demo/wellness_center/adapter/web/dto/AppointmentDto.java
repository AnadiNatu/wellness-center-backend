package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.BookingType;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.models.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class AppointmentDto {
    public record ParticipantDto(@NotBlank String name, String phone) {}

    public record BookingRequest(
            @NotNull
            UUID serviceId,

            @NotNull
            LocalDate appointmentDate,   // yyyy-MM-dd

            @NotNull
            LocalTime startTime,         // HH:mm, must match a service slot

            @NotNull
            BookingType bookingType,

            @Min(1)
            Integer numberOfParticipants, // GROUP only (min 2); ignored for INDIVIDUAL

            @Valid
            List<ParticipantDto> participantDetails,

            @Size(max = 1000)
            String userNotes) {}

    public record CancelRequest(@Size(max = 500) String reason) {}

    public record RejectRequest(@Size(max = 500) String reason) {}

    public record NotesRequest(@Size(max = 2000) String notes) {}

    public record RescheduleRequest(@NotNull LocalDate appointmentDate, @NotNull LocalTime startTime) {}

    public record MeetingLinkRequest(String meetingLink, String meetingPlatform, String location) {}

    public record SessionResponse(
            UUID sessionGroupId, UUID serviceId, String serviceName, LocalDate date,
            LocalTime startTime, LocalTime endTime, String location, String meetingPlatform,
            int capacity, int reservedSeats, int remainingSeats, boolean bookable) {}

    public record AppointmentResponse(
            UUID id, String bookingReference, UUID userId,
            String customerName, String customerEmail, String customerPhone,   // admin only
            UUID serviceId, String serviceName, UUID sessionGroupId,
            LocalDate appointmentDate, LocalTime startTime, LocalTime endTime,
            BookingType bookingType, Integer numberOfParticipants, Integer maxParticipants,
            List<ParticipantDto> participantDetails, AppointmentStatus appointmentStatus,
            String meetingLink, String meetingPlatform, String location,
            String adminNotes,                                                  // admin only
            String userNotes, String rejectionReason, String cancellationReason,
            LocalDateTime approvedAt, LocalDateTime cancelledAt,
            LocalDateTime createdAt, LocalDateTime updatedAt) {

        /** Users only see the meeting link once the booking is APPROVED. customer may be null. */
        public static AppointmentResponse of(Appointment a, String serviceName, boolean admin, User customer) {
            List<ParticipantDto> people = a.getParticipantDetails() == null ? List.of()
                    : a.getParticipantDetails().stream().map(p -> new ParticipantDto(p.getName(), p.getPhone())).toList();
            boolean showLink = admin || a.getAppointmentStatus() == AppointmentStatus.APPROVED;
            boolean showCustomer = admin && customer != null;
            return new AppointmentResponse(
                    a.getId(), a.getBookingReference(), a.getUserId(),
                    showCustomer ? customer.getFirstName() + " " + customer.getLastName() : null,
                    showCustomer ? customer.getEmail() : null,
                    showCustomer ? customer.getPhoneNumber() : null,
                    a.getServiceId(), serviceName, a.getSessionGroupId(),
                    a.getAppointmentDate(), a.getStartTime(), a.getEndTime(),
                    a.getBookingType(), a.getNumberOfParticipants(), a.getMaxParticipants(),
                    people, a.getAppointmentStatus(),
                    showLink ? a.getMeetingLink() : null, a.getMeetingPlatform(), a.getLocation(),
                    admin ? a.getAdminNotes() : null,
                    a.getUserNotes(), a.getRejectionReason(), a.getCancellationReason(),
                    a.getApprovedAt(), a.getCancelledAt(), a.getCreatedAt(), a.getUpdatedAt());
        }
    }
}