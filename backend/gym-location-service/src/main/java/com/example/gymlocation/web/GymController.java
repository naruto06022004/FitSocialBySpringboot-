package com.example.gymlocation.web;

import com.example.gymlocation.service.GymService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class GymController {
    private final GymService gymService;

    @GetMapping("/api/gyms")
    public ResponseEntity<Map<String, Object>> list() {
        return ResponseEntity.ok(Map.of("data", gymService.list()));
    }

    @PostMapping("/api/gyms")
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateGymBody body) {
        return ResponseEntity.ok(Map.of("data", gymService.create(jwt, body.getName(), body.getAddress(), body.getLatitude(), body.getLongitude())));
    }

    @Data
    public static class CreateGymBody {
        private String name;
        private String address;
        private Double latitude;
        private Double longitude;
    }
}
