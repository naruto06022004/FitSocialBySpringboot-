package com.example.socialfeed.service;

import com.example.socialfeed.domain.FeedComment;
import com.example.socialfeed.domain.FeedPost;
import com.example.socialfeed.domain.PostRating;
import com.example.socialfeed.integration.RedisAuditLogger;
import com.example.socialfeed.integration.RedisFeedListCache;
import com.example.socialfeed.integration.SocialFeedEvent;
import com.example.socialfeed.integration.SocialKafkaPublisher;
import com.example.socialfeed.repo.FeedCommentRepository;
import com.example.socialfeed.repo.FeedPostRepository;
import com.example.socialfeed.repo.PostRatingRepository;
import com.example.socialfeed.security.JwtFeedMapper;
import com.example.socialfeed.web.CommentBody;
import com.example.socialfeed.web.CreatePostBody;
import com.example.socialfeed.web.RatingBody;
import com.example.socialfeed.web.UpdatePostBody;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FeedService {

    private final FeedPostRepository postRepository;
    private final FeedCommentRepository commentRepository;
    private final PostRatingRepository ratingRepository;
    private final RedisFeedListCache feedListCache;
    private final RedisAuditLogger auditLogger;
    private final SocialKafkaPublisher kafkaPublisher;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPosts(String kind) {
        String cacheKey = "exercise".equalsIgnoreCase(kind) ? "exercise" : "all";
        return feedListCache.get(cacheKey).orElseGet(() -> {
            List<FeedPost> list = "exercise".equalsIgnoreCase(kind)
                    ? postRepository.findAllByKindOrderByCreatedAtDesc("exercise")
                    : postRepository.findAllByOrderByCreatedAtDesc();
            List<Map<String, Object>> maps = list.stream().map(this::toPostMap).toList();
            feedListCache.put(cacheKey, new ArrayList<>(maps));
            return maps;
        });
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPost(long id) {
        FeedPost post = postRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        return toPostMap(post);
    }

    @Transactional
    public Map<String, Object> createPost(Jwt jwt, CreatePostBody body) {
        String sub = JwtFeedMapper.subject(jwt);
        if (!"normal".equalsIgnoreCase(body.getKind()) && !"exercise".equalsIgnoreCase(body.getKind())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "kind must be normal or exercise");
        }
        if ("exercise".equalsIgnoreCase(body.getKind())) {
            if (body.getExercise() == null || body.getExercise().get("name") == null
                    || body.getExercise().get("name").toString().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "exercise.name required for exercise posts");
            }
        }
        Instant now = Instant.now();
        FeedPost post = FeedPost.builder()
                .authorExternalId(sub)
                .kind(body.getKind().toLowerCase())
                .title(body.getTitle().trim())
                .content(StringUtils.hasText(body.getContent()) ? body.getContent().trim() : null)
                .exercise("exercise".equalsIgnoreCase(body.getKind()) ? body.getExercise() : null)
                .createdAt(now)
                .updatedAt(now)
                .build();
        FeedPost saved = postRepository.save(post);
        feedListCache.evictAll();
        auditLogger.append("POST_CREATED", sub, Map.of("postId", saved.getId()));
        kafkaPublisher.publish(SocialFeedEvent.builder()
                .type("POST_CREATED")
                .postId(saved.getId())
                .actorExternalId(sub)
                .postAuthorExternalId(sub)
                .postTitle(saved.getTitle())
                .detail("kind=" + saved.getKind())
                .timestampEpochMillis(now.toEpochMilli())
                .build());
        return toPostMap(saved);
    }

    @Transactional
    public Map<String, Object> updatePost(long id, Jwt jwt, UpdatePostBody body) {
        FeedPost post = postRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        assertOwnerOrStaff(jwt, post);
        if (StringUtils.hasText(body.getTitle())) {
            post.setTitle(body.getTitle().trim());
        }
        if (body.getContent() != null) {
            post.setContent(body.getContent().isBlank() ? null : body.getContent().trim());
        }
        post.setUpdatedAt(Instant.now());
        FeedPost saved = postRepository.save(post);
        feedListCache.evictAll();
        auditLogger.append("POST_UPDATED", JwtFeedMapper.subject(jwt), Map.of("postId", id));
        kafkaPublisher.publish(SocialFeedEvent.builder()
                .type("POST_UPDATED")
                .postId(id)
                .actorExternalId(JwtFeedMapper.subject(jwt))
                .detail("")
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
        return toPostMap(saved);
    }

    @Transactional
    public void deletePost(long id, Jwt jwt) {
        FeedPost post = postRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        assertOwnerOrStaff(jwt, post);
        commentRepository.deleteByPost_Id(id);
        ratingRepository.deleteByPost_Id(id);
        postRepository.delete(post);
        feedListCache.evictAll();
        auditLogger.append("POST_DELETED", JwtFeedMapper.subject(jwt), Map.of("postId", id));
        kafkaPublisher.publish(SocialFeedEvent.builder()
                .type("POST_DELETED")
                .postId(id)
                .actorExternalId(JwtFeedMapper.subject(jwt))
                .detail("")
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listComments(long postId) {
        FeedPost post = postRepository.findById(postId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        return commentRepository.findByPostOrderByCreatedAtAsc(post).stream().map(this::toCommentMap).toList();
    }

    @Transactional
    public Map<String, Object> addComment(long postId, Jwt jwt, CommentBody body) {
        FeedPost post = postRepository.findById(postId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!"exercise".equalsIgnoreCase(post.getKind())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comments only allowed on exercise posts");
        }
        String sub = JwtFeedMapper.subject(jwt);
        FeedComment c = FeedComment.builder()
                .post(post)
                .authorExternalId(sub)
                .body(body.getBody().trim())
                .createdAt(Instant.now())
                .build();
        FeedComment saved = commentRepository.save(c);
        feedListCache.evictAll();
        auditLogger.append("COMMENT_CREATED", sub, Map.of("postId", postId, "commentId", saved.getId()));
        kafkaPublisher.publish(SocialFeedEvent.builder()
                .type("COMMENT_CREATED")
                .postId(postId)
                .actorExternalId(sub)
                .postAuthorExternalId(post.getAuthorExternalId())
                .postTitle(post.getTitle())
                .commentId(saved.getId())
                .detail("commentId=" + saved.getId())
                .timestampEpochMillis(Instant.now().toEpochMilli())
                .build());
        return toCommentMap(saved);
    }

    @Transactional
    public Map<String, Object> ratePost(long postId, Jwt jwt, RatingBody body) {
        FeedPost post = postRepository.findById(postId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!"exercise".equalsIgnoreCase(post.getKind())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating only for exercise posts");
        }
        String voter = JwtFeedMapper.subject(jwt);
        int stars = body.getStars();
        PostRating rating = ratingRepository.findByPost_IdAndVoterExternalId(postId, voter).orElse(null);
        Instant now = Instant.now();
        if (rating == null) {
            rating = PostRating.builder().post(post).voterExternalId(voter).stars(stars).build();
        } else {
            rating.setStars(stars);
        }
        ratingRepository.save(rating);
        feedListCache.evictAll();
        auditLogger.append("RATING_UPSERT", voter, Map.of("postId", postId, "stars", stars));
        kafkaPublisher.publish(SocialFeedEvent.builder()
                .type("RATING_UPSERTED")
                .postId(postId)
                .actorExternalId(voter)
                .postAuthorExternalId(post.getAuthorExternalId())
                .postTitle(post.getTitle())
                .stars(stars)
                .detail("stars=" + stars)
                .timestampEpochMillis(now.toEpochMilli())
                .build());
        return toPostMap(postRepository.findById(postId).orElseThrow());
    }

    private void assertOwnerOrStaff(Jwt jwt, FeedPost post) {
        String sub = JwtFeedMapper.subject(jwt);
        if (!sub.equals(post.getAuthorExternalId()) && !JwtFeedMapper.isAdminOrStaff(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to modify this post");
        }
    }

    private Map<String, Object> toCommentMap(FeedComment c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId().intValue());
        m.put("user_id", displayUserId(c.getAuthorExternalId()));
        m.put("body", c.getBody());
        m.put("created_at", c.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> toPostMap(FeedPost p) {
        Object[] rr = ratingRepository.avgStarsAndCount(p.getId());
        double avg = 0;
        long rc = 0;
        if (rr != null && rr.length >= 2) {
            if (rr[0] instanceof Number n) {
                avg = n.doubleValue();
            }
            if (rr[1] instanceof Number n) {
                rc = n.longValue();
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId().intValue());
        m.put("created_at", p.getCreatedAt().toString());
        m.put("user_id", displayUserId(p.getAuthorExternalId()));
        m.put("kind", p.getKind());
        m.put("title", p.getTitle());
        m.put("content", p.getContent() != null ? p.getContent() : "");
        if (p.getExercise() != null && !p.getExercise().isEmpty()) {
            m.put("exercise", p.getExercise());
        }
        m.put("like_count", 0);
        if ("exercise".equalsIgnoreCase(p.getKind())) {
            m.put("rating_avg", avg);
            m.put("rating_count", rc);
        }
        return m;
    }

    private static String displayUserId(String externalId) {
        return String.valueOf(Math.abs(externalId.hashCode()));
    }
}
