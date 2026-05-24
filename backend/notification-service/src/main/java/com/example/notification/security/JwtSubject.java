package com.example.notification.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Objects;

public final class JwtSubject {
    private JwtSubject() {}

    public static String subject(Jwt jwt) {
        return Objects.requireNonNullElse(jwt.getSubject(), "");
    }
}
