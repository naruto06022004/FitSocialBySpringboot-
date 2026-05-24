package com.example.socialfeed.web;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdatePostBody {

    @Size(max = 500)
    private String title;

    @Size(max = 50000)
    private String content;
}
