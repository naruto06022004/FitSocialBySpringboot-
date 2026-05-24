package com.example.workoutservice.service;

import com.example.workoutservice.domain.Exercise;
import com.example.workoutservice.integration.RedisAuditLogger;
import com.example.workoutservice.integration.WorkoutEvent;
import com.example.workoutservice.integration.WorkoutKafkaPublisher;
import com.example.workoutservice.repo.ExerciseRepository;
import com.example.workoutservice.security.JwtWorkoutMapper;
import com.example.workoutservice.web.UpsertExerciseRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExerciseCatalogService {

    private final ExerciseRepository exerciseRepository;
    private final RedisAuditLogger auditLogger;
    private final WorkoutKafkaPublisher kafkaPublisher;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Jwt jwt, Boolean approved, String search) {
        requireStaff(jwt);
        String s = search == null ? "" : search.trim();
        return exerciseRepository.search(approved, s).stream().map(this::toMap).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(Jwt jwt, long id) {
        requireStaff(jwt);
        Exercise e = exerciseRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
        return toMap(e);
    }

    @Transactional
    public Map<String, Object> create(Jwt jwt, UpsertExerciseRequest body) {
        requireStaff(jwt);
        Instant now = Instant.now();
        Exercise e = Exercise.builder()
                .name(body.getName().trim())
                .type(body.getType().trim())
                .difficulty(body.getDifficulty())
                .met(body.getMet())
                .coeff(body.getCoeff() != null ? body.getCoeff() : 1.0)
                .approved(body.isApproved())
                .postsCount(0)
                .ratingAvg(0.0)
                .ratingCount(0)
                .createdAt(now)
                .updatedAt(now)
                .build();
        Exercise saved = exerciseRepository.save(e);
        String sub = JwtWorkoutMapper.subject(jwt);
        auditLogger.append("EXERCISE_CREATED", sub, Map.of("exerciseId", saved.getId()));
        kafkaPublisher.publish(WorkoutEvent.builder()
                .type("EXERCISE_CREATED")
                .exerciseId(saved.getId())
                .actorExternalId(sub)
                .detail(saved.getName())
                .timestampEpochMillis(now.toEpochMilli())
                .build());
        return toMap(saved);
    }

    @Transactional
    public Map<String, Object> update(Jwt jwt, long id, UpsertExerciseRequest body) {
        requireStaff(jwt);
        Exercise e = exerciseRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found"));
        applyBody(e, body);
        e.setUpdatedAt(Instant.now());
        Exercise saved = exerciseRepository.save(e);
        String sub = JwtWorkoutMapper.subject(jwt);
        auditLogger.append("EXERCISE_UPDATED", sub, Map.of("exerciseId", id));
        kafkaPublisher.publish(WorkoutEvent.builder()
                .type("EXERCISE_UPDATED")
                .exerciseId(id)
                .actorExternalId(sub)
                .detail(saved.getName())
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
        return toMap(saved);
    }

    @Transactional
    public void delete(Jwt jwt, long id) {
        requireStaff(jwt);
        if (!exerciseRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Exercise not found");
        }
        exerciseRepository.deleteById(id);
        String sub = JwtWorkoutMapper.subject(jwt);
        auditLogger.append("EXERCISE_DELETED", sub, Map.of("exerciseId", id));
        kafkaPublisher.publish(WorkoutEvent.builder()
                .type("EXERCISE_DELETED")
                .exerciseId(id)
                .actorExternalId(sub)
                .detail("")
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
    }

    private void requireStaff(Jwt jwt) {
        if (!JwtWorkoutMapper.isAdminOrStaff(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin or staff role required");
        }
    }

    private void applyBody(Exercise e, UpsertExerciseRequest body) {
        e.setName(body.getName().trim());
        e.setType(body.getType().trim());
        e.setDifficulty(body.getDifficulty());
        e.setMet(body.getMet());
        e.setCoeff(body.getCoeff() != null ? body.getCoeff() : 1.0);
        e.setApproved(body.isApproved());
    }

    private Map<String, Object> toMap(Exercise e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId().intValue());
        m.put("name", e.getName());
        m.put("type", e.getType());
        m.put("difficulty", e.getDifficulty());
        m.put("met", e.getMet());
        m.put("coeff", e.getCoeff());
        m.put("is_approved", e.isApproved());
        m.put("posts_count", e.getPostsCount());
        m.put("rating_avg", e.getRatingAvg());
        m.put("rating_count", e.getRatingCount());
        m.put("created_at", e.getCreatedAt().toString());
        m.put("updated_at", e.getUpdatedAt().toString());
        return m;
    }
}
