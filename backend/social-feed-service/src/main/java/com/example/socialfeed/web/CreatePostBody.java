package com.example.socialfeed.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Map;

@Data
public class CreatePostBody {

    @NotBlank
    @Size(max = 32)
    private String kind;

    @NotBlank
    @Size(max = 500)
    private String title;

    @Size(max = 50000)
    private String content;

    private Map<String, Object> exercise;
}
