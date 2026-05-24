package com.example.admin.bootstrap;

import com.example.admin.domain.RoleDefinition;
import com.example.admin.repo.RoleDefinitionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RoleBootstrap implements ApplicationRunner {

    private final RoleDefinitionRepository roleRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (roleRepository.count() > 0) {
            return;
        }
        roleRepository.save(def("user", "Student", perms(false, false, false, false, false, false)));
        roleRepository.save(def("staff", "Teacher", perms(true, true, false, false, true, false)));
        roleRepository.save(def("admin", "Admin", perms(true, true, true, true, true, true)));
    }

    private RoleDefinition def(String key, String label, Map<String, Object> perms) throws Exception {
        return RoleDefinition.builder()
                .roleKey(key)
                .label(label)
                .permissionsJson(objectMapper.writeValueAsString(perms))
                .build();
    }

    private static Map<String, Object> perms(boolean admin, boolean users, boolean posts, boolean exercises, boolean ranking, boolean roles) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("admin_access", admin);
        p.put("users_manage", users);
        p.put("posts_manage", posts);
        p.put("exercises_manage", exercises);
        p.put("ranking_manage", ranking);
        p.put("roles_manage", roles);
        return p;
    }
}
