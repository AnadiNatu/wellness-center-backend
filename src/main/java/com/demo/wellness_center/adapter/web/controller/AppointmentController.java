package com.demo.wellness_center.adapter.web.controller;

import com.demo.wellness_center.adapter.web.dto.AppointmentDto;
import com.demo.wellness_center.adapter.web.service.AppointmentService;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointments;

    @GetMapping("/available-sessions")
    public List<AppointmentDto.SessionResponse> sessions(
            @RequestParam UUID serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return appointments.availableSessions(serviceId, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentDto.AppointmentResponse book(Authentication a, @Valid @RequestBody AppointmentDto.BookingRequest r) {
        return appointments.book(id(a), r);
    }

    @GetMapping("/my-bookings")
    public List<AppointmentDto.AppointmentResponse> myBookings(Authentication a,
                                                               @RequestParam(required = false) AppointmentStatus status,
                                                               @RequestParam(defaultValue = "0") int page,
                                                               @RequestParam(defaultValue = "20") int size) {
        return appointments.myBookings(id(a), status, page, size);
    }

    @GetMapping("/{id}")
    public AppointmentDto.AppointmentResponse one(Authentication a, @PathVariable UUID id) {
        boolean admin = a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
        return appointments.getOne(id, id(a), admin);
    }

    @PostMapping("/{id}/cancel")
    public AppointmentDto.AppointmentResponse cancel(Authentication a, @PathVariable UUID id,
                                                     @RequestBody(required = false) AppointmentDto.CancelRequest r) {
        return appointments.cancelOwn(id, id(a), r == null ? null : r.reason());
    }

    private UUID id(Authentication a) {
        return UUID.fromString(a.getName());
    }

}