package com.example.userprofile.security;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class RolePermissions {

    private RolePermissions() {}

    public static Map<String, Boolean> forRole(String roleKey) {
        String key = roleKey == null ? "user" : roleKey.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "admin" -> perms(true, true, true, true, true, true);
            case "staff" -> perms(true, true, false, false, true, false);
            default -> perms(false, false, false, false, false, false);
        };
    }

    public static String labelFor(String roleKey) {
        String key = roleKey == null ? "user" : roleKey.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "admin" -> "Admin";
            case "staff" -> "Teacher";
            case "user" -> "Student";
            default -> roleKey;
        };
    }

    private static Map<String, Boolean> perms(
            boolean adminAccess,
            boolean users,
            boolean posts,
            boolean exercises,
            boolean ranking,
            boolean roles) {
        Map<String, Boolean> p = new LinkedHashMap<>();
        p.put("admin_access", adminAccess);
        p.put("users_manage", users);
        p.put("posts_manage", posts);
        p.put("exercises_manage", exercises);
        p.put("ranking_manage", ranking);
        p.put("roles_manage", roles);
        return p;
    }
}
