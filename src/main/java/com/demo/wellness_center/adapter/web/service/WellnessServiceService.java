package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.WellnessDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface WellnessServiceService {

    public List<WellnessDto.ServiceResponse> listPublic();
    public List<WellnessDto.ServiceResponse> listFeatured();
    public WellnessDto.ServiceResponse getPublic(UUID id);
    public List<WellnessDto.ServiceResponse> listAdmin(int page, int size);
    public WellnessDto.ServiceResponse getAdmin(UUID id);
    public WellnessDto.ServiceResponse create(WellnessDto.ServiceRequest r, UUID adminId);
    public WellnessDto.ServiceResponse update(UUID id, WellnessDto.ServiceRequest r);
    public WellnessDto.ServiceResponse setActive(UUID id, boolean active);
    public void delete(UUID id);
    public WellnessDto.ServiceResponse updateImage(UUID id, MultipartFile file);

}