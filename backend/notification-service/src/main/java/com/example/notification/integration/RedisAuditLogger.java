package com.example.notification.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisAuditLogger {
    private final StringRedisTemplate redis;
    private final ObjectMapper om;
    @Value("${app.redis.audit-log-key}") private String key;

    public void append(String action, String actor, Map<String, Object> detail) {
        try {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("ts", Instant.now().toString());
            line.put("action", action);
            line.put("actor", actor);
            if (detail != null && !detail.isEmpty()) line.put("detail", detail);
            redis.opsForList().leftPush(key, om.writeValueAsString(line));
            redis.opsForList().trim(key, 0, 1999);
        } catch (Exception e) {
            log.warn("Redis audit skipped: {}", e.getMessage());
        }
    }
}
