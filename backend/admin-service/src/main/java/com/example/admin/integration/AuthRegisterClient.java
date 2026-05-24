package com.example.admin.integration;

import com.example.admin.config.AppRetryProperties;
import com.example.admin.support.NonBlockingRetry;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Map;

@Component
public class AuthRegisterClient {

    private final WebClient.Builder webClientBuilder;
    private final NonBlockingRetry nonBlockingRetry;
    private final AppRetryProperties retryProperties;

    public AuthRegisterClient(
            @LoadBalanced WebClient.Builder webClientBuilder,
            NonBlockingRetry nonBlockingRetry,
            AppRetryProperties retryProperties) {
        this.webClientBuilder = webClientBuilder;
        this.nonBlockingRetry = nonBlockingRetry;
        this.retryProperties = retryProperties;
    }

    public void register(String name, String email, String password) {
        registerMono(name, email, password).block(retryProperties.webClientTimeout());
    }

    public Mono<Void> registerMono(String name, String email, String password) {
        return nonBlockingRetry.onScheduler(
                webClientBuilder.build()
                        .post()
                        .uri("lb://auth-service/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of(
                                "username", email,
                                "email", email,
                                "password", password,
                                "firstName", name != null && !name.isBlank() ? name : email,
                                "lastName", ""
                        ))
                        .retrieve()
                        .toBodilessEntity()
                        .timeout(retryProperties.webClientTimeout())
                        .then()
                        .onErrorMap(WebClientResponseException.class, e -> {
                            if (nonBlockingRetry.isRetryable(e)) {
                                return e;
                            }
                            String body = e.getResponseBodyAsString();
                            String msg = body != null && !body.isBlank() ? body : e.getMessage();
                            return new ResponseStatusException(HttpStatus.BAD_GATEWAY, msg);
                        })
                        .onErrorMap(Throwable.class, e -> {
                            if (e instanceof ResponseStatusException) {
                                return e;
                            }
                            if (nonBlockingRetry.isRetryable(e)) {
                                return e;
                            }
                            return new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage());
                        }));
    }
}
