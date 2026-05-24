package com.example.admin.service;

import com.example.admin.domain.AdminUserExtra;
import com.example.admin.domain.RoleDefinition;
import com.example.admin.integration.AuthRegisterClient;
import com.example.admin.repo.AdminUserExtraRepository;
import com.example.admin.repo.RoleDefinitionRepository;
import com.example.admin.security.JwtStaff;
import com.example.admin.user.UserProfileJdbc;
import com.example.admin.user.UserProfileJdbc.ProfileRow;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final int LIST_LIMIT = 5000;

    private final UserProfileJdbc userProfileJdbc;
    private final AdminUserExtraRepository extraRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final AuthRegisterClient authRegisterClient;

    @Transactional(readOnly = true)
    public Map<String, Object> listUsers(Jwt jwt) {
        JwtStaff.require(jwt);
        List<ProfileRow> rows = userProfileJdbc.listAll(LIST_LIMIT);
        Map<Long, AdminUserExtra> extras = loadExtras(rows.stream().map(ProfileRow::id).toList());
        Map<String, String> labelByKey = roleLabels();
        List<Map<String, Object>> data = rows.stream()
                .map(p -> toUserMap(p, extras.get(p.id()), labelByKey.getOrDefault(p.role().toLowerCase(Locale.ROOT), defaultLabel(p.role()))))
                .toList();
        List<Map<String, Object>> roleOptions = roleDefinitionRepository.findAll().stream()
                .sorted(Comparator.comparing(RoleDefinition::getRoleKey))
                .map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("key", r.getRoleKey());
                    m.put("label", r.getLabel());
                    return m;
                })
                .toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("role_options", roleOptions);
        return Map.of("data", data, "meta", meta);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getUser(Jwt jwt, long id) {
        JwtStaff.require(jwt);
        ProfileRow p = userProfileJdbc.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        AdminUserExtra ex = extraRepository.findById(id).orElse(null);
        Map<String, String> labelByKey = roleLabels();
        return Map.of("data", toUserMap(p, ex, labelByKey.getOrDefault(p.role().toLowerCase(Locale.ROOT), defaultLabel(p.role()))));
    }

    @Transactional
    public Map<String, Object> createUser(Jwt jwt, Map<String, Object> body) {
        JwtStaff.require(jwt);
        if (body == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body required");
        }
        String name = Objects.toString(body.get("name"), "").trim();
        String email = Objects.toString(body.get("email"), "").trim();
        String password = Objects.toString(body.get("password"), "");
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name, email, password required");
        }
        authRegisterClient.register(name, email, password);
        return Map.of("data", Map.of("ok", true, "message", "User registered in Keycloak. Profile row appears after first login /api/me."));
    }

    @Transactional
    public Map<String, Object> updateUser(Jwt jwt, long id, Map<String, Object> body) {
        JwtStaff.require(jwt);
        ProfileRow current = userProfileJdbc.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String displayName = body != null && body.containsKey("name")
                ? Objects.toString(body.get("name"), "").trim()
                : current.displayName();
        String email = body != null && body.containsKey("email")
                ? Objects.toString(body.get("email"), "").trim()
                : current.email();
        String role = body != null && body.containsKey("role")
                ? Objects.toString(body.get("role"), "").trim()
                : current.role();
        if (displayName.isEmpty() || email.isEmpty() || role.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid update");
        }
        userProfileJdbc.updateFields(id, displayName, email, role);

        AdminUserExtra ex = extraRepository.findById(id).orElseGet(() -> AdminUserExtra.builder().userId(id).status("Active").build());
        if (body != null) {
            if (body.containsKey("avatar_url")) {
                ex.setAvatarUrl(nullableString(body.get("avatar_url")));
            }
            if (body.containsKey("bio")) {
                ex.setBio(nullableString(body.get("bio")));
            }
            if (body.containsKey("gym_name")) {
                ex.setGymName(nullableString(body.get("gym_name")));
            }
            if (body.containsKey("status")) {
                String s = Objects.toString(body.get("status"), "Active").trim();
                ex.setStatus(s.isEmpty() ? "Active" : s);
            }
        }
        extraRepository.save(ex);

        ProfileRow updated = userProfileJdbc.findById(id).orElseThrow();
        Map<String, String> labelByKey = roleLabels();
        return Map.of("data", toUserMap(updated, ex, labelByKey.getOrDefault(updated.role().toLowerCase(Locale.ROOT), defaultLabel(updated.role()))));
    }

    @Transactional
    public void deleteUser(Jwt jwt, long id) {
        JwtStaff.require(jwt);
        if (userProfileJdbc.findById(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        extraRepository.deleteById(id);
        userProfileJdbc.deleteById(id);
    }

    private Map<Long, AdminUserExtra> loadExtras(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return extraRepository.findByUserIdIn(ids).stream().collect(Collectors.toMap(AdminUserExtra::getUserId, e -> e));
    }

    private Map<String, String> roleLabels() {
        return roleDefinitionRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getRoleKey().toLowerCase(Locale.ROOT), RoleDefinition::getLabel, (a, b) -> a));
    }

    private static String defaultLabel(String role) {
        return switch (role.toLowerCase(Locale.ROOT)) {
            case "admin" -> "Admin";
            case "staff" -> "Teacher";
            default -> "Student";
        };
    }

    private Map<String, Object> toUserMap(ProfileRow p, AdminUserExtra ex, String roleLabel) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", (int) p.id());
        m.put("name", p.displayName());
        m.put("email", p.email());
        m.put("role", p.role());
        m.put("role_label", roleLabel);
        m.put("status", ex != null && ex.getStatus() != null ? ex.getStatus() : "Active");
        m.put("avatar_url", ex != null ? ex.getAvatarUrl() : null);
        m.put("bio", ex != null ? ex.getBio() : null);
        m.put("gym_name", ex != null ? ex.getGymName() : null);
        m.put("created_at", p.createdAt().toString());
        m.put("updated_at", p.updatedAt().toString());
        return m;
    }

    private static String nullableString(Object v) {
        if (v == null) {
            return null;
        }
        String s = v.toString().trim();
        return s.isEmpty() ? null : s;
    }
}
