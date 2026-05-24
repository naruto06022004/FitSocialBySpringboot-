package com.example.userprofile.integration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisProfileCache {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Value("${app.redis.profile-cache-prefix}")
    private String cachePrefix;

    @Value("${app.redis.cache-ttl-seconds}")
    private long cacheTtlSeconds;

    public Optional<Map<String, Object>> get(String externalId) {
        try {
            String key = cachePrefix + externalId;
            String json = redis.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, new TypeReference<>() {}));
        } catch (Exception e) {
            log.warn("Redis profile cache get skipped: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void put(String externalId, Map<String, Object> payload) {
        try {
            String key = cachePrefix + externalId;
            String json = objectMapper.writeValueAsString(payload);
            redis.opsForValue().set(key, json, Duration.ofSeconds(cacheTtlSeconds));
        } catch (Exception e) {
            log.warn("Redis profile cache put skipped: {}", e.getMessage());
        }
    }

    public void evict(String externalId) {
        try {
            redis.delete(cachePrefix + externalId);
        } catch (Exception e) {
            log.warn("Redis profile cache evict skipped: {}", e.getMessage());
        }
    }
}
