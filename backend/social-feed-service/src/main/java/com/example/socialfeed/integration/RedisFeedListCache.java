package com.example.socialfeed.integration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisFeedListCache {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Value("${app.redis.feed-cache-prefix}")
    private String prefix;

    @Value("${app.redis.feed-cache-ttl-seconds}")
    private long ttlSeconds;

    public Optional<List<Map<String, Object>>> get(String kindKey) {
        try {
            String json = redis.opsForValue().get(prefix + kindKey);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, new TypeReference<>() {}));
        } catch (Exception e) {
            log.warn("Redis feed cache get skipped: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void put(String kindKey, List<Map<String, Object>> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            redis.opsForValue().set(prefix + kindKey, json, Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("Redis feed cache put skipped: {}", e.getMessage());
        }
    }

    public void evictAll() {
        try {
            redis.delete(prefix + "all");
            redis.delete(prefix + "exercise");
        } catch (Exception e) {
            log.warn("Redis feed cache evict skipped: {}", e.getMessage());
        }
    }
}
