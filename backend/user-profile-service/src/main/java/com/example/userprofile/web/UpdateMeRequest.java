package com.example.userprofile.web;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateMeRequest {

    @Size(max = 255)
    private String name;

    @Size(max = 255)
    private String email;
}
