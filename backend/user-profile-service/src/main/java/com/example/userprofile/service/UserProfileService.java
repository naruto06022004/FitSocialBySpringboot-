package com.example.userprofile.service;

import com.example.userprofile.domain.UserProfile;
import com.example.userprofile.integration.RedisAuditLogger;
import com.example.userprofile.integration.RedisProfileCache;
import com.example.userprofile.integration.UserProfileEvent;
import com.example.userprofile.integration.UserProfileKafkaPublisher;
import com.example.userprofile.repo.UserProfileRepository;
import com.example.userprofile.security.JwtProfileMapper;
import com.example.userprofile.security.RolePermissions;
import com.example.userprofile.web.UpdateMeRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileRepository repository;
    private final RedisProfileCache cache;
    private final RedisAuditLogger auditLogger;
    private final UserProfileKafkaPublisher kafkaPublisher;

    @Transactional(readOnly = true)
    public Map<String, Object> getMe(Jwt jwt) {
        String externalId = JwtProfileMapper.subject(jwt);
        return cache.get(externalId).orElseGet(() -> loadOrCreateAndCache(jwt, externalId));
    }

    private Map<String, Object> loadOrCreateAndCache(Jwt jwt, String externalId) {
        UserProfile profile = repository.findByExternalId(externalId).orElseGet(() -> createFromJwt(jwt, externalId));
        String jwtRole = JwtProfileMapper.resolveRole(jwt);
        if (!jwtRole.equalsIgnoreCase(profile.getRole()) && isPrivileged(jwtRole)) {
            profile.setRole(jwtRole);
            profile.setUpdatedAt(Instant.now());
            profile = repository.save(profile);
            cache.evict(externalId);
        }
        Map<String, Object> body = toResponseMap(profile);
        cache.put(externalId, body);
        return body;
    }

    private static boolean isPrivileged(String role) {
        return "admin".equalsIgnoreCase(role) || "staff".equalsIgnoreCase(role);
    }

    private UserProfile createFromJwt(Jwt jwt, String externalId) {
        Instant now = Instant.now();
        UserProfile p = UserProfile.builder()
                .externalId(externalId)
                .displayName(JwtProfileMapper.preferredUsername(jwt))
                .email(JwtProfileMapper.email(jwt))
                .role(JwtProfileMapper.resolveRole(jwt))
                .createdAt(now)
                .updatedAt(now)
                .build();
        UserProfile saved = repository.save(p);
        auditLogger.append("PROFILE_CREATED", externalId, Map.of("internalId", saved.getId()));
        kafkaPublisher.publish(UserProfileEvent.builder()
                .type("USER_PROFILE_CREATED")
                .externalId(externalId)
                .internalId(saved.getId())
                .displayName(saved.getDisplayName())
                .email(saved.getEmail())
                .role(saved.getRole())
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
        return saved;
    }

    @Transactional
    public Map<String, Object> updateMe(Jwt jwt, UpdateMeRequest req) {
        String externalId = JwtProfileMapper.subject(jwt);
        UserProfile profile = repository.findByExternalId(externalId).orElseGet(() -> createFromJwt(jwt, externalId));

        Map<String, Object> changes = new HashMap<>();
        if (req.getName() != null && !req.getName().isBlank()) {
            profile.setDisplayName(req.getName().trim());
            changes.put("name", profile.getDisplayName());
        }
        if (req.getEmail() != null && !req.getEmail().isBlank()) {
            profile.setEmail(req.getEmail().trim());
            changes.put("email", profile.getEmail());
        }
        profile.setRole(JwtProfileMapper.resolveRole(jwt));
        profile.setUpdatedAt(Instant.now());
        UserProfile saved = repository.save(profile);
        cache.evict(externalId);
        Map<String, Object> body = toResponseMap(saved);
        cache.put(externalId, body);

        auditLogger.append("PROFILE_UPDATED", externalId, changes);
        kafkaPublisher.publish(UserProfileEvent.builder()
                .type("USER_PROFILE_UPDATED")
                .externalId(externalId)
                .internalId(saved.getId())
                .displayName(saved.getDisplayName())
                .email(saved.getEmail())
                .role(saved.getRole())
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
        return body;
    }

    private static Map<String, Object> toResponseMap(UserProfile p) {
        Map<String, Object> m = new HashMap<>();
        String role = p.getRole() == null ? "user" : p.getRole();
        m.put("id", p.getId().intValue());
        m.put("name", p.getDisplayName());
        m.put("email", p.getEmail());
        m.put("role", role);
        m.put("role_label", RolePermissions.labelFor(role));
        m.put("permissions", RolePermissions.forRole(role));
        return m;
    }
}
