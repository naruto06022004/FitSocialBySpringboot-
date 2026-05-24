package com.example.admin.support;

import com.example.admin.config.AppRetryProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@RequiredArgsConstructor
public class NonBlockingRetry {

    private final AppRetryProperties properties;
    private final Scheduler adminRetryScheduler;

    public Retry backoffSpec() {
        return Retry.backoff(properties.maxAttempts(), properties.initialBackoff())
                .maxBackoff(properties.maxBackoff())
                .filter(this::isRetryable)
                .doBeforeRetry(signal -> log.warn(
                        "Retry attempt {} after: {}",
                        signal.totalRetries() + 1,
                        signal.failure().toString()));
    }

    public <T> Mono<T> onScheduler(Mono<T> mono) {
        return mono.subscribeOn(adminRetryScheduler).retryWhen(backoffSpec());
    }

    public Mono<Void> runAsync(Runnable task) {
        return Mono.fromRunnable(task)
                .subscribeOn(adminRetryScheduler)
                .retryWhen(backoffSpec())
                .then();
    }

    public boolean isRetryable(Throwable error) {
        Throwable t = error;
        while (t != null) {
            if (t instanceof NonRetryableEventException) {
                return false;
            }
            if (t instanceof TransientDataAccessException
                    || t instanceof IOException
                    || t instanceof TimeoutException
                    || t instanceof WebClientRequestException) {
                return true;
            }
            if (t instanceof WebClientResponseException w) {
                int code = w.getStatusCode().value();
                return code == 408 || code == 429 || code >= 500;
            }
            t = t.getCause();
        }
        return false;
    }
}
