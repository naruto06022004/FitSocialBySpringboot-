package com.example.workoutservice.web;

import com.example.workoutservice.service.ExerciseCatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/exercises")
@RequiredArgsConstructor
public class AdminExerciseController {

    private final ExerciseCatalogService exerciseCatalogService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Boolean approved,
            @RequestParam(required = false, defaultValue = "") String search) {
        List<Map<String, Object>> data = exerciseCatalogService.list(jwt, approved, search);
        return ResponseEntity.ok(Map.of("data", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> one(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return ResponseEntity.ok(Map.of("data", exerciseCatalogService.get(jwt, id)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpsertExerciseRequest body) {
        return ResponseEntity.ok(Map.of("data", exerciseCatalogService.create(jwt, body)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable long id,
            @Valid @RequestBody UpsertExerciseRequest body) {
        return ResponseEntity.ok(Map.of("data", exerciseCatalogService.update(jwt, id, body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        exerciseCatalogService.delete(jwt, id);
        return ResponseEntity.noContent().build();
    }
}
