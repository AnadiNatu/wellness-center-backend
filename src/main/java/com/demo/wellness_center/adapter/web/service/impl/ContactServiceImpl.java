package com.demo.wellness_center.adapter.web.service.impl;

import com.demo.wellness_center.adapter.web.dto.ActivityLogDto;
import com.demo.wellness_center.adapter.web.dto.AuthDto;
import com.demo.wellness_center.adapter.web.service.ContactService;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.demo.wellness_center.infra.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContactServiceImpl implements ContactService {
    private static final int MAX_PER_IP_PER_HOUR = 5;
    private static final int MAX_PER_EMAIL_PER_HOUR = 3;

    private final NotificationService notifier;
    private final StringRedisTemplate redis;

    public AuthDto.MessageResponse submit(ActivityLogDto.ContactRequest r, String ip) {
        String email = r.email().trim().toLowerCase();
        throttle("contact:ip:" + ip, MAX_PER_IP_PER_HOUR);
        throttle("contact:email:" + email, MAX_PER_EMAIL_PER_HOUR);   // stops using us to mail strangers

        String name = clean(r.name());
        String category = r.category() == null || r.category().isBlank() ? "GENERAL" : clean(r.category()).toUpperCase();
        notifier.adminContactAlert(name, email, clean(r.phoneNumber()), category, clean(r.subject()), r.message().trim());
        notifier.contactAck(email, name);
        return new AuthDto.MessageResponse("Thank you for contacting us. We will get back to you soon");
    }

    /** Single-line text for subjects and names: blocks email header injection. */
    private String clean(String s) {
        return s == null ? "" : s.replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    private void throttle(String key, int max) {
        Long n = null;
        try {
            n = redis.opsForValue().increment(key);
            if (n != null && n == 1) redis.expire(key, Duration.ofHours(1));
        } catch (Exception e) {
            log.warn("Contact rate limit unavailable: {}", e.getMessage());   // Redis down: allow
        }
        if (n != null && n > max) {
            throw new GlobalExceptionHandler.TooManyRequestsException("Too many enquiries. Please try again later");
        }
    }
}
