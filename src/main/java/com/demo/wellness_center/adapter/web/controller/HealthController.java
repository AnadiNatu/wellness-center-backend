package com.demo.wellness_center.adapter.web.controller;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
@Slf4j
public class HealthController {
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;

    @GetMapping
    public Map<String, Object> health() {
        return Map.of("status", "UP", "timestamp", LocalDateTime.now().toString());
    }

    @GetMapping("/test")
    public Map<String, String> test() {
        return Map.of("message", "Wellness Center API is running");
    }

    @GetMapping("/database")
    public ResponseEntity<Map<String, String>> database() {
        try {
            jdbc.queryForObject("select 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (Exception e) {
            log.warn("Database health check failed: {}", e.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "DOWN"));
        }
    }

    @GetMapping("/redis")
    public ResponseEntity<Map<String, String>> redis() {
        try {
            redis.execute((RedisCallback<String>) connection -> connection.ping());
            return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (Exception e) {
            log.warn("Redis health check failed: {}", e.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "DOWN"));
        }
    }
}