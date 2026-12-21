package com.demo.wellness_center.adapter.web.controller;

import com.demo.wellness_center.adapter.web.dto.ReviewDto;
import com.demo.wellness_center.adapter.web.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviews;

    @GetMapping
    public List<ReviewDto.ReviewResponse> list(@RequestParam(required = false) UUID serviceId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return reviews.listPublic(serviceId, page, size);
    }

    @GetMapping("/featured")
    public List<ReviewDto.ReviewResponse> featured() {
        return reviews.featured();
    }

    @GetMapping("/my")
    public List<ReviewDto.ReviewResponse> mine(Authentication a,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return reviews.mine(id(a), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto.ReviewResponse submit(Authentication a, @Valid @RequestBody ReviewDto.ReviewRequest r) {
        return reviews.submit(id(a), r);
    }

    @PutMapping("/{id}")
    public ReviewDto.ReviewResponse update(Authentication a, @PathVariable UUID id, @Valid @RequestBody ReviewDto.ReviewUpdateRequest r) {
        return reviews.update(id(a), id, r);
    }

    private UUID id(Authentication a) {
        return UUID.fromString(a.getName());
    }
}
