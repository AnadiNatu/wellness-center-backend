package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.ReviewDto;

import java.util.List;
import java.util.UUID;

public interface ReviewService {

    public ReviewDto.ReviewResponse submit(UUID userId, ReviewDto.ReviewRequest r);
    public ReviewDto.ReviewResponse update(UUID userId, UUID id, ReviewDto.ReviewUpdateRequest r);
    public List<ReviewDto.ReviewResponse> mine(UUID userId, int page, int size);
    public List<ReviewDto.ReviewResponse> listPublic(UUID serviceId, int page, int size);
    public List<ReviewDto.ReviewResponse> featured();
    public List<ReviewDto.ReviewResponse> listAdmin(UUID serviceId, Boolean approved, Boolean visible, int page, int size);
    public ReviewDto.ReviewResponse approve(UUID id);
    public ReviewDto.ReviewResponse reject(UUID id);
    public ReviewDto.ReviewResponse hide(UUID id);
    public ReviewDto.ReviewResponse reply(UUID id, String reply);

}