package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.AppointmentDto;
import com.demo.wellness_center.adapter.web.service.AppointmentService;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.BookingType;
import com.demo.wellness_center.domain.models.*;
import com.demo.wellness_center.domain.port.AppointmentPort;
import com.demo.wellness_center.domain.port.UserPort;
import com.demo.wellness_center.domain.port.WellnessServicePort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentServiceImpl implements AppointmentService {


    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppointmentPort appointments;
    private final UserPort users;
    private final WellnessServicePort services;
    private final NotificationService notifier;
    private final StringRedisTemplate redis;

    @Value("${app.booking.cancel-hours-before:24}")
    private long cancelHoursBefore;

    // ================= sessions =================

    @Override
    public List<AppointmentDto.SessionResponse> availableSessions(UUID serviceId, LocalDate from, LocalDate to) {
        WellnessService s = activeService(serviceId);
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = to == null ? start.plusDays(14) : to;
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > 31) {
            throw new GlobalExceptionHandler.InvalidOperationException("Date range must be between 0 and 31 days");
        }

        Map<UUID, Integer> reserved = appointments.reservedBySession(serviceId, start, end);
        List<AppointmentDto.SessionResponse> out = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            for (Slot slot : slotsOf(s)) {
                if (!slot.getDayOfWeek().equals(d.getDayOfWeek().name())) continue;
                LocalTime t = LocalTime.parse(slot.getStartTime());
                if (LocalDateTime.of(d, t).isBefore(LocalDateTime.now())) continue;
                UUID sid = sessionId(serviceId, d, t);
                int taken = reserved.getOrDefault(sid, 0);
                int remaining = Math.max(0, s.getMaxParticipants() - taken);
                out.add(new AppointmentDto.SessionResponse(sid, serviceId, s.getServiceName(), d, t,
                        t.plusMinutes(s.getDurationMinutes()), slot.getLocation(), slot.getMeetingPlatform(),
                        s.getMaxParticipants(), taken, remaining, remaining > 0));
            }
        }
        out.sort(Comparator.comparing(AppointmentDto.SessionResponse::date).thenComparing(AppointmentDto.SessionResponse::startTime));
        return out;
    }

    // ================= booking =================

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse book(UUID userId, AppointmentDto.BookingRequest r) {
        User u = users.findById(userId).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(u.getActive()) || !Boolean.TRUE.equals(u.getApproved())) {
            throw new GlobalExceptionHandler.ForbiddenException("Your account is not active");
        }
        if (!Boolean.TRUE.equals(u.getBookingEnabled())) {
            throw new GlobalExceptionHandler.ForbiddenException("Booking is disabled for your account");
        }

        WellnessService s = activeService(r.serviceId());
        LocalDate date = r.appointmentDate();
        LocalTime time = r.startTime().withSecond(0).withNano(0);
        Slot slot = findSlot(s, date, time);
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now())) {
            throw new GlobalExceptionHandler.InvalidOperationException("This session has already started or passed");
        }

        int seats = seatsFor(r);
        List<Participant> people = toParticipants(r.participantDetails(), seats);
        UUID sessionId = sessionId(s.getId(), date, time);

        appointments.lockSession(sessionId);
        int taken = appointments.reservedSeats(sessionId);
        int capacity = s.getMaxParticipants();
        if (taken + seats > capacity) {
            int left = Math.max(0, capacity - taken);
            throw new GlobalExceptionHandler.InvalidOperationException(left == 0
                    ? "This session is full" : "Only " + left + " seat(s) left in this session");
        }

        Appointment a = new Appointment();
        a.setBookingReference(newReference());
        a.setUserId(userId);
        a.setServiceId(s.getId());
        a.setSessionGroupId(sessionId);
        a.setAppointmentDate(date);
        a.setStartTime(time);
        a.setEndTime(time.plusMinutes(s.getDurationMinutes()));
        a.setBookingType(r.bookingType());
        a.setNumberOfParticipants(seats);
        a.setMaxParticipants(capacity);
        a.setParticipantDetails(people);
        a.setAppointmentStatus(AppointmentStatus.PENDING);
        a.setMeetingLink(slot.getMeetingLink());
        a.setMeetingPlatform(slot.getMeetingPlatform());
        a.setLocation(slot.getLocation());
        a.setUserNotes(r.userNotes());
        Appointment saved = appointments.save(a);

        String info = details(s, saved);
        afterCommit(() -> {
            notifier.bookingReceived(u.getEmail(), u.getFirstName(), saved.getBookingReference(), info);
            notifier.adminBookingAlert(saved.getBookingReference(),
                    u.getFirstName() + " " + u.getLastName() + " <" + u.getEmail() + ">", info);
        });
        return one(saved, false);
    }


    // ================= user views =================

    @Override
    public List<AppointmentDto.AppointmentResponse> myBookings(UUID userId, AppointmentStatus status, int page, int size) {
        return respond(appointments.search(status, null, userId, null, null, page, size), false);
    }

    @Override
    public AppointmentDto.AppointmentResponse getOne(UUID id, UUID userId, boolean admin) {
        Appointment a = appointments.findById(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Appointment not found"));
        if (!admin && !a.getUserId().equals(userId)) {
            throw new GlobalExceptionHandler.ResourceNotFoundException("Appointment not found");
        }
        return one(a, admin);
    }

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse cancelOwn(UUID id, UUID userId, String reason) {
        Appointment a = locked(id);
        if (!a.getUserId().equals(userId)) throw new GlobalExceptionHandler.ResourceNotFoundException("Appointment not found");
        requireOpen(a, "cancelled");
        LocalDateTime start = LocalDateTime.of(a.getAppointmentDate(), a.getStartTime());
        if (LocalDateTime.now().plusHours(cancelHoursBefore).isAfter(start)) {
            throw new GlobalExceptionHandler.InvalidOperationException("Bookings can be cancelled up to " + cancelHoursBefore
                    + " hours before the session. Please contact the center");
        }
        Appointment saved = markCancelled(a, reason);
        afterCommitNotify(saved, (u, s) -> {
            notifier.bookingCancelled(u.getEmail(), u.getFirstName(), saved.getBookingReference());
            notifier.adminNotice("Booking cancelled by customer - " + saved.getBookingReference(),
                    u.getEmail() + " cancelled " + details(s, saved) + (reason == null ? "" : "\nReason: " + reason));
        });
        return one(saved, false);
    }

    // ================= admin =================

    @Override
    public List<AppointmentDto.AppointmentResponse> listAdmin(AppointmentStatus status, UUID serviceId, UUID userId,
                                                              LocalDate date, String reference, int page, int size) {
        String ref = (reference == null || reference.isBlank()) ? null : reference.trim().toUpperCase();
        return respond(appointments.search(status, serviceId, userId, date, ref, page, size), true);
    }

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse approve(UUID id, UUID adminId, String notes) {
        Appointment a = locked(id);
        if (a.getAppointmentStatus() != AppointmentStatus.PENDING) {
            throw new GlobalExceptionHandler.InvalidOperationException("Only pending bookings can be approved");
        }
        if (LocalDateTime.of(a.getAppointmentDate(), a.getStartTime()).isBefore(LocalDateTime.now())) {
            throw new GlobalExceptionHandler.InvalidOperationException("This session has already started or passed");
        }
        a.setAppointmentStatus(AppointmentStatus.APPROVED);
        a.setApprovedBy(adminId);
        a.setApprovedAt(LocalDateTime.now());
        if (notes != null) a.setAdminNotes(notes);
        Appointment saved = appointments.save(a);

        afterCommitNotify(saved, (u, s) -> {
            String info = details(s, saved);
            notifier.bookingApproved(u.getEmail(), u.getFirstName(), saved.getBookingReference(), info, saved.getMeetingLink());
            sms(u, to -> notifier.smsBookingConfirmed(to, saved.getBookingReference(), info));
        });
        return one(saved, true);
    }

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse reject(UUID id, String reason) {
        Appointment a = locked(id);
        if (a.getAppointmentStatus() != AppointmentStatus.PENDING) {
            throw new GlobalExceptionHandler.InvalidOperationException("Only pending bookings can be rejected");
        }
        a.setAppointmentStatus(AppointmentStatus.REJECTED);   // seats are released automatically
        a.setRejectionReason(reason);
        Appointment saved = appointments.save(a);
        afterCommitNotify(saved, (u, s) ->
                notifier.bookingRejected(u.getEmail(), u.getFirstName(), saved.getBookingReference(), reason));
        return one(saved, true);
    }

    @Transactional
    public AppointmentDto.AppointmentResponse cancelAsAdmin(UUID id, String reason) {
        Appointment a = locked(id);
        requireOpen(a, "cancelled");
        Appointment saved = markCancelled(a, reason);
        afterCommitNotify(saved, (u, s) ->
                notifier.bookingCancelled(u.getEmail(), u.getFirstName(), saved.getBookingReference()));
        return one(saved, true);
    }

    @Transactional
    public AppointmentDto.AppointmentResponse complete(UUID id) {
        Appointment a = locked(id);
        if (a.getAppointmentStatus() != AppointmentStatus.APPROVED) {
            throw new GlobalExceptionHandler.InvalidOperationException("Only approved bookings can be marked completed");
        }
        if (LocalDateTime.of(a.getAppointmentDate(), a.getStartTime()).isAfter(LocalDateTime.now())) {
            throw new GlobalExceptionHandler.InvalidOperationException("The session has not started yet");
        }
        a.setAppointmentStatus(AppointmentStatus.COMPLETED);
        return one(appointments.save(a), true);
    }

    /** Admin override: any date/time is allowed, but capacity of the new session is still enforced. */
    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse reschedule(UUID id, LocalDate date, LocalTime startTime) {
        Appointment a = locked(id);
        requireOpen(a, "rescheduled");
        WellnessService s = services.findById(a.getServiceId())
                .orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Service not found"));
        LocalTime time = startTime.withSecond(0).withNano(0);
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now())) {
            throw new GlobalExceptionHandler.InvalidOperationException("New time must be in the future");
        }

        UUID newSession = sessionId(s.getId(), date, time);
        if (!newSession.equals(a.getSessionGroupId())) {
            appointments.lockSession(newSession);
            int taken = appointments.reservedSeats(newSession);   // this booking is not counted there yet
            if (taken + a.getNumberOfParticipants() > s.getMaxParticipants()) {
                throw new GlobalExceptionHandler.InvalidOperationException("Not enough seats in the new session");
            }
        }
        a.setAppointmentDate(date);
        a.setStartTime(time);
        a.setEndTime(time.plusMinutes(s.getDurationMinutes()));
        a.setSessionGroupId(newSession);
        a.setMaxParticipants(s.getMaxParticipants());
        Appointment saved = appointments.save(a);

        afterCommitNotify(saved, (u, svc) -> notifier.sendEmail(u.getEmail(),
                "Booking rescheduled - " + saved.getBookingReference(),
                "Hi " + u.getFirstName() + ",\n\nYour booking has been moved: " + details(svc, saved) + "."));
        return one(saved, true);
    }

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse updateMeetingLink(UUID id, AppointmentDto.MeetingLinkRequest r) {
        Appointment a = locked(id);
        if (r.meetingLink() != null) a.setMeetingLink(r.meetingLink().isBlank() ? null : r.meetingLink().trim());
        if (r.meetingPlatform() != null) a.setMeetingPlatform(r.meetingPlatform());
        if (r.location() != null) a.setLocation(r.location());
        Appointment saved = appointments.save(a);

        if (saved.getAppointmentStatus() == AppointmentStatus.APPROVED && saved.getMeetingLink() != null) {
            afterCommitNotify(saved, (u, s) ->
                    notifier.meetingLink(u.getEmail(), u.getFirstName(), saved.getBookingReference(), saved.getMeetingLink()));
        }
        return one(saved, true);
    }

    @Transactional
    @Override
    public AppointmentDto.AppointmentResponse updateNotes(UUID id, String notes) {
        Appointment a = locked(id);
        a.setAdminNotes(notes);
        return one(appointments.save(a), true);
    }

    // ================= reminders =================

    /** Daily job: reminds customers of APPROVED bookings happening tomorrow. A Redis key prevents duplicates. */
    @Scheduled(cron = "${app.booking.reminder-cron:0 0 9 * * *}")
    @Override
    public void sendReminders() {
        try {
            List<Appointment> due = appointments.findApprovedOn(LocalDate.now().plusDays(1));
            if (due.isEmpty()) return;
            Map<UUID, User> usersById = users.findAllByIds(due.stream().map(Appointment::getUserId).collect(Collectors.toSet()))
                    .stream().collect(Collectors.toMap(User::getId, Function.identity()));
            Map<UUID, WellnessService> svcById = services.findAllByIds(due.stream().map(Appointment::getServiceId).collect(Collectors.toSet()))
                    .stream().collect(Collectors.toMap(WellnessService::getId, Function.identity()));

            for (Appointment a : due) {
                User u = usersById.get(a.getUserId());
                WellnessService s = svcById.get(a.getServiceId());
                if (u == null || s == null || !Boolean.TRUE.equals(u.getNotificationEnabled())) continue;
                Boolean first = redis.opsForValue().setIfAbsent("reminded:" + a.getId(), "1", Duration.ofDays(2));
                if (!Boolean.TRUE.equals(first)) continue;
                String info = details(s, a);
                notifier.reminder(u.getEmail(), u.getFirstName(), a.getBookingReference(), info);
                sms(u, to -> notifier.smsReminder(to, info));
            }
        } catch (Exception e) {
            log.error("Reminder job failed: {}", e.getMessage());
        }
    }

    // ================= helpers =================

    public static UUID sessionId(UUID serviceId, LocalDate date, LocalTime time) {
        return UUID.nameUUIDFromBytes((serviceId + "|" + date + "|" + time).getBytes(StandardCharsets.UTF_8));
    }

    private WellnessService activeService(UUID id) {
        WellnessService s = services.findById(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Service not found"));
        if (!Boolean.TRUE.equals(s.getActive())) throw new GlobalExceptionHandler.ResourceNotFoundException("Service not found");
        return s;
    }

    private List<Slot> slotsOf(WellnessService s) {
        return s.getAvailabilitySlots() == null ? List.of() : s.getAvailabilitySlots();
    }

    private Slot findSlot(WellnessService s, LocalDate date, LocalTime time) {
        for (Slot sl : slotsOf(s)) {
            if (sl.getDayOfWeek().equals(date.getDayOfWeek().name()) && LocalTime.parse(sl.getStartTime()).equals(time)) {
                return sl;
            }
        }
        throw new GlobalExceptionHandler.InvalidOperationException("No session is scheduled for this service at that date and time");
    }

    private int seatsFor(AppointmentDto.BookingRequest r) {
        if (r.bookingType() == BookingType.INDIVIDUAL) return 1;
        Integer n = r.numberOfParticipants();
        if (n == null || n < 2) throw new GlobalExceptionHandler.InvalidOperationException("Group bookings need at least 2 participants");
        return n;
    }

    private List<Participant> toParticipants(List<AppointmentDto.ParticipantDto> dtos, int seats) {
        if (dtos == null) return List.of();
        if (dtos.size() > seats) throw new GlobalExceptionHandler.InvalidOperationException("More participant names than seats");
        return dtos.stream().map(d -> {
            Participant p = new Participant();
            p.setName(d.name().trim());
            p.setPhone(d.phone());
            return p;
        }).toList();
    }

    private String newReference() {
        for (int i = 0; i < 5; i++) {
            StringBuilder sb = new StringBuilder("WC-").append(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
            for (int j = 0; j < 6; j++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            String ref = sb.toString();
            if (!appointments.existsByBookingReference(ref)) return ref;
        }
        throw new GlobalExceptionHandler.InvalidOperationException("Could not generate a booking reference. Please retry");
    }

    private Appointment locked(UUID id) {
        return appointments.findByIdForUpdate(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Appointment not found"));
    }

    private void requireOpen(Appointment a, String action) {
        if (a.getAppointmentStatus() != AppointmentStatus.PENDING && a.getAppointmentStatus() != AppointmentStatus.APPROVED) {
            throw new GlobalExceptionHandler.InvalidOperationException("Only pending or approved bookings can be " + action);
        }
    }

    private Appointment markCancelled(Appointment a, String reason) {
        a.setAppointmentStatus(AppointmentStatus.CANCELLED);   // seats are released automatically
        a.setCancellationReason(reason);
        a.setCancelledAt(LocalDateTime.now());
        return appointments.save(a);
    }

    private AppointmentDto.AppointmentResponse one(Appointment a, boolean admin) {
        return respond(List.of(a), admin).get(0);
    }

    // Batch lookups (2 queries total) instead of one query per row.
    private List<AppointmentDto.AppointmentResponse> respond(List<Appointment> list, boolean admin) {
        if (list.isEmpty()) return List.of();
        Map<UUID, String> names = services.findAllByIds(list.stream().map(Appointment::getServiceId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(WellnessService::getId, WellnessService::getServiceName));
        Map<UUID, User> customers = admin
                ? users.findAllByIds(list.stream().map(Appointment::getUserId).collect(Collectors.toSet()))
                  .stream().collect(Collectors.toMap(User::getId, Function.identity()))
                : Map.of();
        return list.stream()
                .map(a -> AppointmentDto.AppointmentResponse.of(a, names.get(a.getServiceId()), admin, customers.get(a.getUserId())))
                .toList();
    }

    private String details(WellnessService s, Appointment a) {
        return s.getServiceName() + " on " + a.getAppointmentDate() + " at " + a.getStartTime()
                + " (" + a.getNumberOfParticipants() + " seat(s))";
    }

    /** Runs the action only after the DB transaction committed, so a rollback never sends a message. */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void afterCommitNotify(Appointment a, BiConsumer<User, WellnessService> action) {
        User u = users.findById(a.getUserId()).orElse(null);
        WellnessService s = services.findById(a.getServiceId()).orElse(null);
        if (u == null || s == null) return;
        afterCommit(() -> action.accept(u, s));
    }

    private void sms(User u, Consumer<String> send) {
        if (Boolean.TRUE.equals(u.getNotificationEnabled()) && u.getPhoneNumber() != null) {
            String p = u.getPhoneNumber();
            send.accept(p.startsWith("+") ? p : (u.getCountryCode() == null ? "" : u.getCountryCode()) + p);
        }
    }

}
