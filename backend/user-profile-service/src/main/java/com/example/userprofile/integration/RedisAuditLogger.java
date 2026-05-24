package com.example.userprofile.integration;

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
    private final ObjectMapper objectMapper;

    @Value("${app.redis.audit-log-key}")
    private String auditLogKey;

    private static final int MAX_ENTRIES = 1000;

    public void append(String action, String externalId, Map<String, Object> detail) {
        try {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("ts", Instant.now().toString());
            line.put("action", action);
            line.put("externalId", externalId);
            if (detail != null && !detail.isEmpty()) {
                line.put("detail", detail);
            }
            String json = objectMapper.writeValueAsString(line);
            redis.opsForList().leftPush(auditLogKey, json);
            redis.opsForList().trim(auditLogKey, 0, MAX_ENTRIES - 1);
        } catch (Exception e) {
            log.warn("Redis audit log skipped: {}", e.getMessage());
        }
    }
}
