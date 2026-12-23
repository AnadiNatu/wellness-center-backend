package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.ReviewDto;
import com.demo.wellness_center.adapter.web.service.ReviewService;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.models.Review;
import com.demo.wellness_center.domain.models.User;
import com.demo.wellness_center.domain.models.WellnessService;
import com.demo.wellness_center.domain.port.AppointmentPort;
import com.demo.wellness_center.domain.port.ReviewPort;
import com.demo.wellness_center.domain.port.UserPort;
import com.demo.wellness_center.domain.port.WellnessServicePort;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.JsonCache;
import com.demo.wellness_center.infra.NotificationService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final String FEATURED_KEY = "cache:reviews:featured";
    private static final int FEATURED_LIMIT = 6;
    private static final int MAX_PUBLIC_PAGE = 50;

    private final ReviewPort reviews;
    private final AppointmentPort appointments;
    private final UserPort users;
    private final WellnessServicePort services;
    private final NotificationService notifier;
    private final JsonCache cache;

    // ================= user =================

    @Override
    public ReviewDto.ReviewResponse submit(UUID userId, ReviewDto.ReviewRequest r) {
        User u = reviewer(userId);
        Appointment a = appointments.findById(r.appointmentId())
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Appointment not found"));
        if (a.getAppointmentStatus() != AppointmentStatus.COMPLETED) {
            throw new GlobalExceptionHandler.InvalidOperationException("You can review only completed appointments");
        }
        if (reviews.existsByAppointmentId(a.getId())) {
            throw new GlobalExceptionHandler.DuplicateResourceException("You already reviewed this appointment");
        }

        Review rv = new Review();
        rv.setUserId(userId);
        rv.setServiceId(a.getServiceId());      // from the appointment, never from the client
        rv.setAppointmentId(a.getId());
        rv.setRating(r.rating());
        rv.setTitle(r.title());
        rv.setComment(r.comment());
        rv.setApproved(false);
        rv.setVisible(true);
        Review saved;
        try {
            saved = reviews.save(rv);
        } catch (DataIntegrityViolationException e) {
            throw new GlobalExceptionHandler.DuplicateResourceException("You already reviewed this appointment");
        }
        notifier.adminNotice("New review awaiting approval",
                "A " + r.rating() + "-star review from " + u.getFirstName() + " " + u.getLastName()
                        + " is waiting for moderation.");
        return respond(List.of(saved), true).get(0);
    }

    /** Editing sends the review back to moderation so approved text cannot be swapped unseen. */
    @Override
    public ReviewDto.ReviewResponse update(UUID userId, UUID id, ReviewDto.ReviewUpdateRequest r) {
        reviewer(userId);
        Review rv = reviews.findById(id).filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Review not found"));
        rv.setRating(r.rating());
        rv.setTitle(r.title());
        rv.setComment(r.comment());
        rv.setApproved(false);
        rv.setVisible(true);
        Review saved = reviews.save(rv);
        evict();
        return respond(List.of(saved), true).get(0);
    }

    @Override
    public List<ReviewDto.ReviewResponse> mine(UUID userId, int page, int size) {
        return respond(reviews.findByUser(userId, page, size), true);
    }

    // ================= public =================

    @Override
    public List<ReviewDto.ReviewResponse> listPublic(UUID serviceId, int page, int size) {
        return respond(reviews.search(serviceId, true, true, page, Math.min(size, MAX_PUBLIC_PAGE)), false);
    }

    @Override
    public List<ReviewDto.ReviewResponse> featured() {
        return cache.list(FEATURED_KEY, new TypeReference<List<ReviewDto.ReviewResponse>>() {},
                () -> respond(reviews.findFeatured(FEATURED_LIMIT), false));
    }

    // ================= admin =================

    @Override
    public List<ReviewDto.ReviewResponse> listAdmin(UUID serviceId, Boolean approved, Boolean visible, int page, int size) {
        return respond(reviews.search(serviceId, approved, visible, page, size), true);
    }

    public ReviewDto.ReviewResponse approve(UUID id) {
        return moderate(id, r -> { r.setApproved(true); r.setVisible(true); });
    }

    public ReviewDto.ReviewResponse reject(UUID id) {
        return moderate(id, r -> { r.setApproved(false); r.setVisible(false); });
    }

    public ReviewDto.ReviewResponse hide(UUID id) {
        return moderate(id, r -> r.setVisible(false));
    }

    public ReviewDto.ReviewResponse reply(UUID id, String reply) {
        return moderate(id, r -> r.setAdminReply(reply.trim()));
    }

    // ================= helpers =================

    private ReviewDto.ReviewResponse moderate(UUID id, Consumer<Review> change) {
        Review r = reviews.findById(id).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("Review not found"));
        change.accept(r);
        Review saved = reviews.save(r);
        evict();
        return respond(List.of(saved), true).get(0);
    }

    private User reviewer(UUID userId) {
        User u = users.findById(userId).orElseThrow(() -> new GlobalExceptionHandler.ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(u.getActive()) || !Boolean.TRUE.equals(u.getApproved())) {
            throw new GlobalExceptionHandler.ForbiddenException("Your account is not active");
        }
        if (!Boolean.TRUE.equals(u.getReviewEnabled())) {
            throw new GlobalExceptionHandler.ForbiddenException("Reviews are disabled for your account");
        }
        return u;
    }

    // 2 batch queries for the whole list instead of 2 per review.
    private List<ReviewDto.ReviewResponse> respond(List<Review> list, boolean full) {
        if (list.isEmpty()) return List.of();
        Set<UUID> serviceIds = list.stream().map(Review::getServiceId).collect(Collectors.toSet());
        Set<UUID> userIds = list.stream().map(Review::getUserId).collect(Collectors.toSet());
        Map<UUID, String> serviceNames = services.findAllByIds(serviceIds).stream()
                .collect(Collectors.toMap(WellnessService::getId, WellnessService::getServiceName));
        Map<UUID, User> usersById = users.findAllByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return list.stream()
                .map(r -> ReviewDto.ReviewResponse.of(r, serviceNames.get(r.getServiceId()),
                        displayName(usersById.get(r.getUserId()), full), full))
                .toList();
    }

    /** Public: "Anna K."  Admin/owner: "Anna Kumar". */
    private String displayName(User u, boolean full) {
        if (u == null) return "Guest";
        String first = u.getFirstName() == null ? "" : u.getFirstName().trim();
        String last = u.getLastName() == null ? "" : u.getLastName().trim();
        if (full) return (first + " " + last).trim();
        return last.isEmpty() ? first : first + " " + last.charAt(0) + ".";
    }

    private void evict() {
        cache.evict(List.of(FEATURED_KEY));
    }
}
