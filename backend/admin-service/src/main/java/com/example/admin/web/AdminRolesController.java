package com.example.admin.web;

import com.example.admin.service.AdminRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AdminRolesController {

    private final AdminRoleService adminRoleService;

    @GetMapping("/api/admin/roles")
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(adminRoleService.list(jwt));
    }

    @PostMapping("/api/admin/roles")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(adminRoleService.create(jwt, body));
    }

    @PutMapping("/api/admin/roles/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(adminRoleService.update(jwt, id, body));
    }

    @DeleteMapping("/api/admin/roles/{id}")
    public ResponseEntity<Map<String, Object>> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ResponseEntity.ok(adminRoleService.delete(jwt, id));
    }
}
