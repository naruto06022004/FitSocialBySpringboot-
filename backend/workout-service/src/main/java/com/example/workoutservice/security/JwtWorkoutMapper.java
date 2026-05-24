package com.example.workoutservice.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class JwtWorkoutMapper {

    private JwtWorkoutMapper() {}

    public static String subject(Jwt jwt) {
        return Objects.requireNonNullElse(jwt.getSubject(), "");
    }

    @SuppressWarnings("unchecked")
    public static String resolveRole(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null) {
            for (Object clientEntry : resourceAccess.values()) {
                if (!(clientEntry instanceof Map<?, ?> clientMap)) {
                    continue;
                }
                Object rolesObj = clientMap.get("roles");
                if (rolesObj instanceof List<?> roles && !roles.isEmpty()) {
                    return normalizeRole(roles.get(0).toString());
                }
            }
        }
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null) {
            Object rolesObj = realmAccess.get("roles");
            if (rolesObj instanceof List<?> roles) {
                for (Object o : roles) {
                    String r = o.toString().toLowerCase();
                    if (r.contains("admin")) {
                        return "admin";
                    }
                    if (r.contains("staff")) {
                        return "staff";
                    }
                }
                if (!roles.isEmpty()) {
                    return normalizeRole(roles.get(0).toString());
                }
            }
        }
        return "user";
    }

    public static boolean isAdminOrStaff(Jwt jwt) {
        String r = resolveRole(jwt);
        return "admin".equals(r) || "staff".equals(r);
    }

    private static String normalizeRole(String raw) {
        String r = raw == null ? "" : raw.toLowerCase();
        if (r.contains("admin")) {
            return "admin";
        }
        if (r.contains("staff")) {
            return "staff";
        }
        return "user";
    }
}
