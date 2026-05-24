package com.example.admin.web;

import com.example.admin.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AdminUsersController {

    private final AdminUserService adminUserService;

    @GetMapping("/api/admin/users")
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(adminUserService.listUsers(jwt));
    }

    @GetMapping("/api/admin/users/{id}")
    public ResponseEntity<Map<String, Object>> one(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ResponseEntity.ok(adminUserService.getUser(jwt, id));
    }

    @PostMapping("/api/admin/users")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(adminUserService.createUser(jwt, body));
    }

    @PutMapping("/api/admin/users/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(adminUserService.updateUser(jwt, id, body));
    }

    @DeleteMapping("/api/admin/users/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        adminUserService.deleteUser(jwt, id);
        return ResponseEntity.noContent().build();
    }
}
