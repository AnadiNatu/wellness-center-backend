package com.demo.wellness_center.adapter.web.controller;

import com.demo.wellness_center.adapter.web.dto.*;
import com.demo.wellness_center.adapter.web.service.*;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.MediaSection;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserService userService;
    private final WellnessServiceService wellnessService;
    private final AppointmentService appointments;
    private final ReviewService reviewService;
    private final ApplicationMediaService mediaService;

    @GetMapping("/users")
    public List<AuthDto.UserResponse> users(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return userService.listUsers(page, size);
    }

    @GetMapping("/users/{id}")
    public AuthDto.UserResponse user(@PathVariable UUID id) {
        return userService.getProfile(id);
    }

    @PatchMapping("/users/{id}/permissions")
    public AuthDto.UserResponse permissions(@PathVariable UUID id, @RequestBody AuthDto.PermissionsRequest r) {
        return userService.updatePermissions(id, r);
    }

    @GetMapping("/services")
    public List<WellnessDto.ServiceResponse> listServices(@RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return wellnessService.listAdmin(page, size);
    }

    @GetMapping("/services/{id}")
    public WellnessDto.ServiceResponse getService(@PathVariable UUID id) {
        return wellnessService.getAdmin(id);
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    public WellnessDto.ServiceResponse createService(Authentication a, @Valid @RequestBody WellnessDto.ServiceRequest r) {
        return wellnessService.create(r, UUID.fromString(a.getName()));
    }

    @PutMapping("/services/{id}")
    public WellnessDto.ServiceResponse updateService(@PathVariable UUID id, @Valid @RequestBody WellnessDto.ServiceRequest r) {
        return wellnessService.update(id, r);
    }

    @PatchMapping("/services/{id}/activate")
    public WellnessDto.ServiceResponse activate(@PathVariable UUID id) {
        return wellnessService.setActive(id, true);
    }

    @PatchMapping("/services/{id}/deactivate")
    public WellnessDto.ServiceResponse deactivate(@PathVariable UUID id) {
        return wellnessService.setActive(id, false);
    }

    @PostMapping("/services/{id}/image")
    public WellnessDto.ServiceResponse serviceImage(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        return wellnessService.updateImage(id, file);
    }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable UUID id) {
        wellnessService.delete(id);
    }

    // ---------- appointments ----------

    @GetMapping("/appointments")
    public List<AppointmentDto.AppointmentResponse> listAppointments(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String ref,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return appointments.listAdmin(status, serviceId, userId, date, ref, page, size);
    }

    @GetMapping("/appointments/{id}")
    public AppointmentDto.AppointmentResponse getAppointment(Authentication a, @PathVariable UUID id) {
        return appointments.getOne(id, adminId(a), true);
    }

    @PatchMapping("/appointments/{id}/approve")
    public AppointmentDto.AppointmentResponse approve(Authentication a, @PathVariable UUID id,
                                                      @RequestBody(required = false) AppointmentDto.NotesRequest r) {
        return appointments.approve(id, adminId(a), r == null ? null : r.notes());
    }

    @PatchMapping("/appointments/{id}/reject")
    public AppointmentDto.AppointmentResponse reject(@PathVariable UUID id, @RequestBody(required = false) AppointmentDto.RejectRequest r) {
        return appointments.reject(id, r == null ? null : r.reason());
    }

    @PatchMapping("/appointments/{id}/reschedule")
    public AppointmentDto.AppointmentResponse reschedule(@PathVariable UUID id, @Valid @RequestBody AppointmentDto.RescheduleRequest r) {
        return appointments.reschedule(id, r.appointmentDate(), r.startTime());
    }

    @PatchMapping("/appointments/{id}/cancel")
    public AppointmentDto.AppointmentResponse cancel(@PathVariable UUID id, @RequestBody(required = false) AppointmentDto.CancelRequest r) {
        return appointments.cancelAsAdmin(id, r == null ? null : r.reason());
    }

    @PatchMapping("/appointments/{id}/complete")
    public AppointmentDto.AppointmentResponse complete(@PathVariable UUID id) {
        return appointments.complete(id);
    }

    @PutMapping("/appointments/{id}/meeting-link")
    public AppointmentDto.AppointmentResponse meetingLink(@PathVariable UUID id, @RequestBody AppointmentDto.MeetingLinkRequest r) {
        return appointments.updateMeetingLink(id, r);
    }

    @PatchMapping("/appointments/{id}/notes")
    public AppointmentDto.AppointmentResponse notes(@PathVariable UUID id, @Valid @RequestBody AppointmentDto.NotesRequest r) {
        return appointments.updateNotes(id, r.notes());
    }

    // ---------- reviews ----------

    @GetMapping("/reviews")
    public List<ReviewDto.ReviewResponse> listReviews(@RequestParam(required = false) UUID serviceId,
                                                      @RequestParam(required = false) Boolean approved,
                                                      @RequestParam(required = false) Boolean visible,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return reviewService.listAdmin(serviceId, approved, visible, page, size);
    }

    @GetMapping("/reviews/featured")
    public List<ReviewDto.ReviewResponse> featuredReviews() {
        return reviewService.featured();
    }

    @PatchMapping("/reviews/{id}/approve")
    public ReviewDto.ReviewResponse approveReview(@PathVariable UUID id) {
        return reviewService.approve(id);
    }

    @PatchMapping("/reviews/{id}/reject")
    public ReviewDto.ReviewResponse rejectReview(@PathVariable UUID id) {
        return reviewService.reject(id);
    }

    @PatchMapping("/reviews/{id}/hide")
    public ReviewDto.ReviewResponse hideReview(@PathVariable UUID id) {
        return reviewService.hide(id);
    }

    @PatchMapping("/reviews/{id}/reply")
    public ReviewDto.ReviewResponse replyReview(@PathVariable UUID id, @Valid @RequestBody ReviewDto.ReplyRequest r) {
        return reviewService.reply(id, r.reply());
    }

    // ---------- application media ----------

    @GetMapping("/media")
    public List<ApplicationMediaDto.MediaResponse> listMedia(@RequestParam(required = false) MediaSection section,
                                                             @RequestParam(required = false) Boolean active,
                                                             @RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "20") int size) {
        return mediaService.listAdmin(section, active, page, size);
    }

    @GetMapping("/media/{id}")
    public ApplicationMediaDto.MediaResponse getMedia(@PathVariable UUID id) {
        return mediaService.getAdmin(id);
    }

    @PostMapping("/media/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationMediaDto.MediaResponse uploadMedia(Authentication a,
                                                         @RequestParam("file") MultipartFile file,
                                                         @RequestParam String title,
                                                         @RequestParam MediaSection section,
                                                         @RequestParam(required = false) String description,
                                                         @RequestParam(required = false) String altText,
                                                         @RequestParam(required = false) Integer displayOrder,
                                                         @RequestParam(required = false) Boolean isFeatured) {
        ApplicationMediaDto.MediaUpdateRequest info = new ApplicationMediaDto.MediaUpdateRequest(title, description, altText, section, displayOrder, true, isFeatured);
        return mediaService.upload(file, info, adminId(a));
    }

    @PutMapping("/media/reorder")
    public AuthDto.MessageResponse reorderMedia(@Valid @RequestBody ApplicationMediaDto.ReorderRequest r) {
        mediaService.reorder(r);
        return new AuthDto.MessageResponse("Order updated");
    }

    @PutMapping("/media/{id}")
    public ApplicationMediaDto.MediaResponse updateMedia(@PathVariable UUID id, @Valid @RequestBody ApplicationMediaDto.MediaUpdateRequest r) {
        return mediaService.updateInfo(id, r);
    }

    @PostMapping("/media/{id}/replace")
    public ApplicationMediaDto.MediaResponse replaceMedia(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        return mediaService.replace(id, file);
    }

    @PatchMapping("/media/{id}/activate")
    public ApplicationMediaDto.MediaResponse activateMedia(@PathVariable UUID id) {
        return mediaService.setActive(id, true);
    }

    @PatchMapping("/media/{id}/deactivate")
    public ApplicationMediaDto.MediaResponse deactivateMedia(@PathVariable UUID id) {
        return mediaService.setActive(id, false);
    }

    @DeleteMapping("/media/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedia(@PathVariable UUID id) {
        mediaService.delete(id);
    }

    private UUID adminId(Authentication a) {
        return UUID.fromString(a.getName());
    }

}