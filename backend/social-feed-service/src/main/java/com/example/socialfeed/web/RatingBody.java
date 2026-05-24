package com.example.socialfeed.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RatingBody {

    @NotNull
    @Min(1)
    @Max(5)
    private Integer stars;
}
