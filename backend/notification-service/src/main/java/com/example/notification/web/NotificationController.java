package com.example.notification.web;

import com.example.notification.service.NotificationService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/api/notifications")
    public ResponseEntity<Map<String, Object>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "page", defaultValue = "1") int page) {
        return ResponseEntity.ok(notificationService.list(jwt, page));
    }

    @PostMapping("/api/notifications")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateBody body) {
        Map<String, Object> data = notificationService.createSelf(jwt,
                body != null ? body.getTitle() : null,
                body != null ? body.getBody() : null);
        return ResponseEntity.ok(Map.of("data", data));
    }

    @PostMapping("/api/notifications/read-all")
    public ResponseEntity<Map<String, Object>> readAll(@AuthenticationPrincipal Jwt jwt) {
        int n = notificationService.markAllRead(jwt);
        return ResponseEntity.ok(Map.of("data", Map.of("updated", n)));
    }

    @Data
    public static class CreateBody {
        private String title;
        private String body;
    }
}
