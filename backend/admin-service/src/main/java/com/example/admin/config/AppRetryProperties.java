package com.example.admin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.retry")
public record AppRetryProperties(
        int maxAttempts,
        Duration initialBackoff,
        Duration maxBackoff,
        Duration webClientTimeout
) {
    public AppRetryProperties {
        if (maxAttempts < 1) {
            maxAttempts = 3;
        }
        if (initialBackoff == null) {
            initialBackoff = Duration.ofMillis(200);
        }
        if (maxBackoff == null) {
            maxBackoff = Duration.ofSeconds(5);
        }
        if (webClientTimeout == null) {
            webClientTimeout = Duration.ofSeconds(25);
        }
    }
}
