package com.example.admin.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

public final class JwtStaff {
    private JwtStaff() {}

    @SuppressWarnings("unchecked")
    public static boolean isAdminOrStaff(Jwt jwt) {
        Map<String, Object> ra = jwt.getClaim("realm_access");
        if (ra != null) {
            List<String> roles = (List<String>) ra.get("roles");
            if (roles != null) {
                for (String r : roles) {
                    String x = r.toLowerCase();
                    if (x.contains("admin") || x.contains("staff")) return true;
                }
            }
        }
        Map<String, Object> res = jwt.getClaim("resource_access");
        if (res != null) {
            for (Object v : res.values()) {
                if (v instanceof Map<?, ?> m) {
                    Object rs = m.get("roles");
                    if (rs instanceof List<?> list) {
                        for (Object o : list) {
                            String x = o.toString().toLowerCase();
                            if (x.contains("admin") || x.contains("staff")) return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static void require(Jwt jwt) {
        if (!isAdminOrStaff(jwt)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }
}
