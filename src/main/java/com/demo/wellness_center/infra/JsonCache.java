package com.demo.wellness_center.infra;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;


@Component
@RequiredArgsConstructor
@Slf4j
public class JsonCache {

    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public <T> List<T> list(String key, TypeReference<List<T>> type, Supplier<List<T>> loader) {
        return get(key, type, TTL, loader);
    }

    public <T> T get(String key, TypeReference<T> type, Duration ttl, Supplier<T> loader) {
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) return mapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("Cache read failed for {}: {}", key, e.getMessage());
        }
        T data = loader.get();
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(data), ttl);
        } catch (Exception e) {
            log.warn("Cache write failed for {}: {}", key, e.getMessage());
        }
        return data;
    }

    public void evict(Collection<String> keys) {
        try {
            redis.delete(keys);
        } catch (Exception e) {
            log.warn("Cache eviction failed (entries expire on their own): {}", e.getMessage());
        }
    }
}