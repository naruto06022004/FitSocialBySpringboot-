package com.example.admin.service;

import com.example.admin.domain.RoleDefinition;
import com.example.admin.repo.RoleDefinitionRepository;
import com.example.admin.security.JwtStaff;
import com.example.admin.user.UserProfileJdbc;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AdminRoleService {

    private final RoleDefinitionRepository roleRepository;
    private final UserProfileJdbc userProfileJdbc;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public Map<String, Object> list(Jwt jwt) {
        JwtStaff.require(jwt);
        List<Map<String, Object>> data = roleRepository.findAll().stream().sorted((a, b) -> Long.compare(a.getId(), b.getId())).map(this::toRow).toList();
        return Map.of("data", data);
    }

    @Transactional
    public Map<String, Object> create(Jwt jwt, Map<String, Object> body) {
        JwtStaff.require(jwt);
        if (body == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body required");
        }
        String key = Objects.toString(body.get("key"), "").trim().toLowerCase(Locale.ROOT);
        String label = Objects.toString(body.get("label"), "").trim();
        if (key.isEmpty() || label.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "key and label required");
        }
        if (roleRepository.findByRoleKey(key).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role key exists");
        }
        Map<String, Object> perms = extractPerms(body.get("permissions"));
        RoleDefinition saved;
        try {
            saved = roleRepository.save(RoleDefinition.builder()
                    .roleKey(key)
                    .label(label)
                    .permissionsJson(objectMapper.writeValueAsString(perms))
                    .build());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        return Map.of("data", toRow(saved));
    }

    @Transactional
    public Map<String, Object> update(Jwt jwt, long id, Map<String, Object> body) {
        JwtStaff.require(jwt);
        RoleDefinition r = roleRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (body == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body required");
        }
        if (body.containsKey("label")) {
            String label = Objects.toString(body.get("label"), "").trim();
            if (!label.isEmpty()) {
                r.setLabel(label);
            }
        }
        if (body.containsKey("permissions")) {
            Map<String, Object> perms = extractPerms(body.get("permissions"));
            try {
                r.setPermissionsJson(objectMapper.writeValueAsString(perms));
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            }
        }
        return Map.of("data", toRow(roleRepository.save(r)));
    }

    @Transactional
    public Map<String, Object> delete(Jwt jwt, long id) {
        JwtStaff.require(jwt);
        RoleDefinition r = roleRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("user".equalsIgnoreCase(r.getRoleKey())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete base role 'user'");
        }
        int n = userProfileJdbc.reassignRoleKey(r.getRoleKey(), "user");
        roleRepository.deleteById(id);
        return Map.of("reassigned_users", n);
    }

    private Map<String, Object> toRow(RoleDefinition r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId().intValue());
        m.put("key", r.getRoleKey());
        m.put("label", r.getLabel());
        m.put("permissions", parsePerms(r.getPermissionsJson()));
        return m;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractPerms(Object raw) {
        if (raw instanceof Map<?, ?> m) {
            return new LinkedHashMap<>((Map<String, Object>) m);
        }
        return Map.of(
                "admin_access", false,
                "users_manage", false,
                "posts_manage", false,
                "exercises_manage", false,
                "ranking_manage", false,
                "roles_manage", false
        );
    }

    private Map<String, Object> parsePerms(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }
}
