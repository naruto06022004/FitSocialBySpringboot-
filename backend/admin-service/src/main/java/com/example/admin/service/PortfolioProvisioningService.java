package com.example.admin.service;

import com.example.admin.domain.AdminUserExtra;
import com.example.admin.repo.AdminUserExtraRepository;
import com.example.admin.support.NonBlockingRetry;
import com.example.admin.support.NonRetryableEventException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Mono;

/**
 * Creates default {@code admin_user_extra} when {@code USER_PROFILE_CREATED} is received.
 * Processing is async + exponential backoff retry without blocking the Kafka poll thread.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PortfolioProvisioningService {

    private final AdminUserExtraRepository extraRepository;
    private final ObjectMapper objectMapper;
    private final NonBlockingRetry nonBlockingRetry;
    private final TransactionTemplate transactionTemplate;

    public void handleEventAsync(String json, Acknowledgment acknowledgment) {
        nonBlockingRetry
                .onScheduler(provisionOnce(json))
                .doOnSuccess(v -> acknowledge(acknowledgment))
                .onErrorResume(error -> {
                    if (!nonBlockingRetry.isRetryable(error)) {
                        log.warn("Non-retryable user-profile event, acknowledging to skip: {}", error.toString());
                        acknowledge(acknowledgment);
                        return Mono.empty();
                    }
                    return Mono.error(error);
                })
                .doOnError(e -> log.error(
                        "Portfolio provisioning failed after retries; offset not committed: {}",
                        e.toString()))
                .subscribe();
    }

    private static void acknowledge(Acknowledgment acknowledgment) {
        if (acknowledgment != null) {
            acknowledgment.acknowledge();
        }
    }

    private Mono<Void> provisionOnce(String json) {
        return Mono.fromRunnable(() -> transactionTemplate.executeWithoutResult(status -> {
                    try {
                        JsonNode root = objectMapper.readTree(json);
                        if (!"USER_PROFILE_CREATED".equals(root.path("type").asText())) {
                            return;
                        }
                        long userId = root.path("internalId").asLong(0);
                        if (userId <= 0) {
                            return;
                        }
                        if (extraRepository.existsById(userId)) {
                            return;
                        }
                        AdminUserExtra row = AdminUserExtra.builder()
                                .userId(userId)
                                .status("Active")
                                .avatarUrl(null)
                                .bio("")
                                .gymName("")
                                .build();
                        extraRepository.save(row);
                        log.info("Default admin portfolio row created for user_id={}", userId);
                    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                        throw new NonRetryableEventException(e);
                    } catch (RuntimeException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }))
                .then();
    }
}
