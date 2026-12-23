package com.demo.wellness_center.adapter.web.service;

import com.demo.wellness_center.adapter.web.dto.ApplicationMediaDto;
import com.demo.wellness_center.domain.enums.MediaSection;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ApplicationMediaService {

    public List<ApplicationMediaDto.MediaResponse> listPublic(String section);
    public List<ApplicationMediaDto.MediaResponse> listFeatured();
    public List<ApplicationMediaDto.MediaResponse> listAdmin(MediaSection section, Boolean active, int page, int size);
    public ApplicationMediaDto.MediaResponse getAdmin(UUID id);
    public ApplicationMediaDto.MediaResponse upload(MultipartFile file, ApplicationMediaDto.MediaUpdateRequest info, UUID adminId);
    public ApplicationMediaDto.MediaResponse updateInfo(UUID id, ApplicationMediaDto.MediaUpdateRequest r);
    public ApplicationMediaDto.MediaResponse setActive(UUID id, boolean active);
    public ApplicationMediaDto.MediaResponse replace(UUID id, MultipartFile file);
    public void reorder(ApplicationMediaDto.ReorderRequest r);
    public void delete(UUID id);
    public String key(MediaSection s);
}