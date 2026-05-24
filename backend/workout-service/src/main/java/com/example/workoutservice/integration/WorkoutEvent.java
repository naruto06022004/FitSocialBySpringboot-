package com.example.workoutservice.integration;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkoutEvent {
    private String type;
    private Long exerciseId;
    private String actorExternalId;
    private String detail;
    private long timestampEpochMillis;
}
