package com.example.userprofile.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class JwtProfileMapper {

    private JwtProfileMapper() {}

    public static String subject(Jwt jwt) {
        return Objects.requireNonNullElse(jwt.getSubject(), "");
    }

    public static String preferredUsername(Jwt jwt) {
        String u = jwt.getClaimAsString("preferred_username");
        if (u != null && !u.isBlank()) {
            return u;
        }
        String name = jwt.getClaimAsString("name");
        if (name != null && !name.isBlank()) {
            return name;
        }
        return subject(jwt);
    }

    public static String email(Jwt jwt) {
        String e = jwt.getClaimAsString("email");
        return e != null ? e : "";
    }

    @SuppressWarnings("unchecked")
    public static String resolveRole(Jwt jwt) {
        String fromRealm = pickPrivilegedRole(roleNames(jwt.getClaim("realm_access")));
        if (fromRealm != null) {
            return fromRealm;
        }
        String fromResource = pickPrivilegedRole(roleNamesFromResourceAccess(jwt.getClaim("resource_access")));
        if (fromResource != null) {
            return fromResource;
        }
        return "user";
    }

    @SuppressWarnings("unchecked")
    private static List<String> roleNames(Map<String, Object> access) {
        if (access == null) {
            return List.of();
        }
        Object rolesObj = access.get("roles");
        if (!(rolesObj instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream().map(Object::toString).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<String> roleNamesFromResourceAccess(Map<String, Object> resourceAccess) {
        if (resourceAccess == null) {
            return List.of();
        }
        return resourceAccess.values().stream()
                .filter(v -> v instanceof Map<?, ?>)
                .flatMap(v -> roleNames((Map<String, Object>) v).stream())
                .toList();
    }

    private static String pickPrivilegedRole(List<String> roles) {
        if (roles.isEmpty()) {
            return null;
        }
        for (String raw : roles) {
            if ("admin".equals(normalizeRole(raw))) {
                return "admin";
            }
        }
        for (String raw : roles) {
            if ("staff".equals(normalizeRole(raw))) {
                return "staff";
            }
        }
        for (String raw : roles) {
            String r = raw == null ? "" : raw.toLowerCase();
            if (r.startsWith("default-roles-")) {
                continue;
            }
            return normalizeRole(raw);
        }
        return normalizeRole(roles.get(0));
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
