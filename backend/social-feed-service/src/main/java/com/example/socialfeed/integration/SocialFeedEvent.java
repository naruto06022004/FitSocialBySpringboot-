package com.example.socialfeed.integration;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SocialFeedEvent {
    private String type;
    private Long postId;
    private String actorExternalId;
    /** Post owner — used by notification-service for comment/rating alerts. */
    private String postAuthorExternalId;
    private String postTitle;
    private Long commentId;
    private Integer stars;
    private String detail;
    private long timestampEpochMillis;
}
