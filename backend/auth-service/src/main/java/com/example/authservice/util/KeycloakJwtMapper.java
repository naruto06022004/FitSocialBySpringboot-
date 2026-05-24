package com.example.authservice.util;

import com.example.authservice.response.SessionUserDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class KeycloakJwtMapper {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private KeycloakJwtMapper() {}

    public static SessionUserDto toSessionUser(String accessToken) {
        Map<String, Object> claims = decodeJwtPayload(accessToken);
        String sub = Objects.toString(claims.get("sub"), "");
        int id = Math.abs(sub.hashCode());
        String email = Objects.toString(claims.get("email"), "");
        String name = Objects.toString(claims.get("preferred_username"), "");
        if (name.isEmpty()) {
            name = Objects.toString(claims.get("name"), "");
        }
        if (name.isEmpty()) {
            name = email;
        }
        String role = resolveRole(claims);
        return SessionUserDto.builder()
                .id(id)
                .name(name)
                .email(email)
                .role(role)
                .roleLabel(RolePermissions.labelFor(role))
                .permissions(RolePermissions.forRole(role))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static String resolveRole(Map<String, Object> claims) {
        String fromRealm = pickPrivilegedRole(roleNames((Map<String, Object>) claims.get("realm_access")));
        if (fromRealm != null) {
            return fromRealm;
        }
        String fromResource = pickPrivilegedRole(roleNamesFromResourceAccess(
                (Map<String, Object>) claims.get("resource_access")));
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
            String n = normalizeRole(raw);
            if ("admin".equals(n)) {
                return "admin";
            }
        }
        for (String raw : roles) {
            String n = normalizeRole(raw);
            if ("staff".equals(n)) {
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

    private static Map<String, Object> decodeJwtPayload(String jwt) {
        String[] parts = jwt.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String payload = parts[1];
        payload = padBase64(payload);
        byte[] decoded = Base64.getUrlDecoder().decode(payload);
        try {
            return MAPPER.readValue(new String(decoded, StandardCharsets.UTF_8), new TypeReference<>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot read JWT payload", e);
        }
    }

    private static String padBase64(String segment) {
        int mod = segment.length() % 4;
        if (mod == 2) {
            return segment + "==";
        }
        if (mod == 3) {
            return segment + "=";
        }
        return segment;
    }
}
