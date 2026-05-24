package com.example.notification.service;

import com.example.notification.domain.InAppNotification;
import com.example.notification.repo.InAppNotificationRepository;
import com.example.notification.repo.UserProfileRefRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class SocialNotificationIngestService {

    private final ObjectMapper objectMapper;
    private final UserProfileRefRepository profileRepository;
    private final InAppNotificationRepository notificationRepository;

    @Transactional
    public void handleSocialEvent(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            String type = root.path("type").asText();
            String actorExternalId = root.path("actorExternalId").asText(null);
            String postAuthorExternalId = root.path("postAuthorExternalId").asText(null);
            String postTitle = root.path("postTitle").asText("");
            long postId = root.path("postId").asLong(0);

            if (!"COMMENT_CREATED".equals(type) && !"RATING_UPSERTED".equals(type)) {
                return;
            }
            if (actorExternalId == null || postAuthorExternalId == null) {
                return;
            }
            if (actorExternalId.equals(postAuthorExternalId)) {
                return;
            }

            long ownerUserId = profileRepository.findByExternalId(postAuthorExternalId)
                    .map(u -> u.getId())
                    .orElse(0L);
            if (ownerUserId <= 0) {
                return;
            }

            String title = "New activity";
            String body;
            if ("COMMENT_CREATED".equals(type)) {
                long commentId = root.path("commentId").asLong(0);
                title = "New comment";
                body = "Someone commented on your post"
                        + (postId > 0 ? " (#" + postId + ")" : "")
                        + (commentId > 0 ? " — comment #" + commentId : "")
                        + (postTitle.isBlank() ? "" : ": " + postTitle);
            } else {
                int stars = root.path("stars").asInt(0);
                title = "New rating";
                body = "Someone rated your post"
                        + (postId > 0 ? " (#" + postId + ")" : "")
                        + (stars > 0 ? " — " + stars + "★" : "")
                        + (postTitle.isBlank() ? "" : ": " + postTitle);
            }

            notificationRepository.save(InAppNotification.builder()
                    .userId(ownerUserId)
                    .title(title)
                    .body(body)
                    .readFlag(false)
                    .createdAt(Instant.now())
                    .build());
        } catch (Exception e) {
            log.warn("Social notification ingest skipped: {}", e.getMessage());
        }
    }
}

