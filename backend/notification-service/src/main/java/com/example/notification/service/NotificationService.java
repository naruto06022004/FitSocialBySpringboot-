package com.example.notification.service;

import com.example.notification.domain.InAppNotification;
import com.example.notification.integration.NotificationEvent;
import com.example.notification.integration.NotificationKafkaPublisher;
import com.example.notification.integration.RedisAuditLogger;
import com.example.notification.repo.InAppNotificationRepository;
import com.example.notification.repo.UserProfileRefRepository;
import com.example.notification.security.JwtSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int PAGE_SIZE = 20;

    private final InAppNotificationRepository notificationRepository;
    private final UserProfileRefRepository profileRepository;
    private final RedisAuditLogger auditLogger;
    private final NotificationKafkaPublisher kafkaPublisher;

    private long requireUserId(Jwt jwt) {
        return profileRepository.findByExternalId(JwtSubject.subject(jwt))
                .map(u -> u.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
                        "Create your profile via GET /api/me first."));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(Jwt jwt, int page) {
        long uid = requireUserId(jwt);
        int p = Math.max(page, 1);
        Page<InAppNotification> slice = notificationRepository.findByUserIdOrderByIdDesc(uid, PageRequest.of(p - 1, PAGE_SIZE));
        List<Map<String, Object>> data = slice.getContent().stream().map(this::toRow).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("current_page", p);
        meta.put("per_page", PAGE_SIZE);
        meta.put("total", slice.getTotalElements());
        meta.put("last_page", Math.max(1, slice.getTotalPages()));
        return Map.of("data", data, "meta", meta);
    }

    @Transactional
    public Map<String, Object> createSelf(Jwt jwt, String title, String body) {
        long uid = requireUserId(jwt);
        Instant now = Instant.now();
        InAppNotification n = InAppNotification.builder()
                .userId(uid)
                .title(title == null || title.isBlank() ? "Notice" : title.trim())
                .body(body == null ? "" : body.trim())
                .readFlag(false)
                .createdAt(now)
                .build();
        n = notificationRepository.save(n);
        auditLogger.append("NOTIFICATION_CREATED", JwtSubject.subject(jwt), Map.of("id", n.getId()));
        kafkaPublisher.send(NotificationEvent.builder()
                .type("NOTIFICATION_CREATED")
                .notificationId(n.getId())
                .userId(uid)
                .ts(now.toEpochMilli())
                .build());
        return toRow(n);
    }

    @Transactional
    public int markAllRead(Jwt jwt) {
        long uid = requireUserId(jwt);
        int n = notificationRepository.markAllRead(uid);
        auditLogger.append("NOTIFICATIONS_MARK_READ", JwtSubject.subject(jwt), Map.of("count", n));
        return n;
    }

    private Map<String, Object> toRow(InAppNotification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId().intValue());
        m.put("title", n.getTitle());
        m.put("body", n.getBody());
        m.put("read", n.isReadFlag());
        m.put("created_at", n.getCreatedAt().toString());
        return m;
    }
}
