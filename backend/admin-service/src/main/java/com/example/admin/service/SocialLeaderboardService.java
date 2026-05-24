package com.example.admin.service;

import com.example.admin.support.NonBlockingRetry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.WeekFields;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocialLeaderboardService {

    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redis;
    private final NonBlockingRetry nonBlockingRetry;

    @Value("${app.redis.leaderboard.zset-prefix}")
    private String zsetPrefix;

    @Value("${app.redis.leaderboard.post-hash-prefix}")
    private String postHashPrefix;

    public void handleSocialEventAsync(String json, Acknowledgment acknowledgment) {
        nonBlockingRetry
                .onScheduler(processOnce(json))
                .doOnSuccess(v -> acknowledge(acknowledgment))
                .doOnError(e -> log.error("Leaderboard update failed after retries; offset not committed: {}", e.toString()))
                .subscribe();
    }

    private static void acknowledge(Acknowledgment acknowledgment) {
        if (acknowledgment != null) {
            acknowledgment.acknowledge();
        }
    }

    private Mono<Void> processOnce(String json) {
        return Mono.fromRunnable(() -> {
                    try {
                        JsonNode root = objectMapper.readTree(json);
                        String type = root.path("type").asText();
                        if (!"RATING_UPSERTED".equals(type)) {
                            return;
                        }
                        long postId = root.path("postId").asLong(0);
                        if (postId <= 0) {
                            return;
                        }
                        String title = root.path("postTitle").asText("");

                        // Save post title for response (best-effort).
                        if (!title.isBlank()) {
                            redis.opsForHash().put(postHashPrefix + postId, "title", title);
                        }

                        String key = zsetPrefix + weekBucket();
                        redis.opsForZSet().incrementScore(key, String.valueOf(postId), 1.0);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })
                .then();
    }

    private static String weekBucket() {
        Instant now = Instant.now();
        WeekFields wf = WeekFields.of(Locale.getDefault());
        int week = now.atZone(ZoneOffset.UTC).get(wf.weekOfWeekBasedYear());
        int year = now.atZone(ZoneOffset.UTC).get(wf.weekBasedYear());
        return year + "-W" + week;
    }
}

