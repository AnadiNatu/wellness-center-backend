package com.demo.wellness_center.adapter.web.controller;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.dto.ApplicationMediaDto;
import com.demo.wellness_center.adapter.web.dto.AuthDto;
import com.demo.wellness_center.adapter.web.dto.WellnessDto;
import com.demo.wellness_center.adapter.web.service.ApplicationMediaService;
import com.demo.wellness_center.adapter.web.service.ContactService;
import com.demo.wellness_center.adapter.web.service.WellnessServiceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class PublicController {

    private final WellnessServiceService services;
    private final ApplicationMediaService media;
    private final ContactService contact;

    @GetMapping("/api/services")
    public List<WellnessDto.ServiceResponse> services() {
        return services.listPublic();
    }

    @GetMapping("/api/services/featured")
    public List<WellnessDto.ServiceResponse> featured() {
        return services.listFeatured();
    }

    @GetMapping("/api/services/{id}")
    public WellnessDto.ServiceResponse service(@PathVariable UUID id) {
        return services.getPublic(id);
    }

    // ---------- application media ----------

    @GetMapping("/api/media/featured")
    public List<ApplicationMediaDto.MediaResponse> featuredMedia() {
        return media.listFeatured();
    }

    /** section = home | about | gallery | services | testimonials */
    @GetMapping("/api/media/{section}")
    public List<ApplicationMediaDto.MediaResponse> mediaBySection(@PathVariable String section) {
        return media.listPublic(section);
    }

    // ---------- contact ----------

    @PostMapping("/api/contact")
    public AuthDto.MessageResponse contact(@Valid @RequestBody ActivityLogDto.ContactRequest r, HttpServletRequest request) {
        return contact.submit(r, request.getRemoteAddr());
    }
}