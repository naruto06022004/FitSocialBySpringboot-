package com.example.workoutservice.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpsertExerciseRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @NotBlank
    @Size(max = 64)
    private String type;

    @Min(1)
    @Max(5)
    private int difficulty = 2;

    private BigDecimal met;

    private Double coeff;

    @JsonProperty("is_approved")
    private boolean approved;
}
