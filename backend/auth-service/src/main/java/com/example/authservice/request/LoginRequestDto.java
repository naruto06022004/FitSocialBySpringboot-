package com.example.authservice.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginRequestDto {
    /** Keycloak username; accepts `email` as alias. */
    @JsonAlias({"email"})
    private String username;
    private String password;
}
