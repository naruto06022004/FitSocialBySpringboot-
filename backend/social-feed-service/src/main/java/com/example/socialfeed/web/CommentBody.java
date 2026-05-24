package com.example.socialfeed.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CommentBody {

    @NotBlank
    @Size(max = 4000)
    private String body;
}
