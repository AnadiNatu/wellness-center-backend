package com.demo.wellness_center.filter;

import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)   // right after RequestLoggingFilter so the trace id is set
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    @Value("${app.rate-limit.auth-per-minute:30}")
    private int limit;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !"POST".equals(req.getMethod()) || !req.getRequestURI().startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        boolean blocked = false;
        try {
            String key = "rl:auth:" + req.getRemoteAddr() + ":" + (System.currentTimeMillis() / 60_000);
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1) redis.expire(key, Duration.ofMinutes(2));
            blocked = count != null && count > limit;
        } catch (Exception e) {
            log.warn("Rate limit skipped, Redis unavailable: {}", e.getClass().getSimpleName());
        }
        if (blocked) {
            res.setHeader("Retry-After", "60");
            GlobalExceptionHandler.writeJson(mapper, req, res, 429, "Too many requests. Please slow down");
            return;
        }
        chain.doFilter(req, res);
    }
}