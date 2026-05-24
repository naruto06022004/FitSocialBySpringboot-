package com.example.admin.web;

import com.example.admin.security.JwtStaff;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.WeekFields;
import java.util.Locale;

@RestController
@RequiredArgsConstructor
public class AdminLeaderboardController {

    private final StringRedisTemplate redis;

    @Value("${app.redis.leaderboard.zset-prefix}")
    private String zsetPrefix;

    @Value("${app.redis.leaderboard.post-hash-prefix}")
    private String postHashPrefix;

    @GetMapping("/api/admin/leaderboards/exercise-posts/votes")
    public ResponseEntity<Map<String, Object>> exercisePostVotes(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "period", defaultValue = "week") String period) {
        JwtStaff.require(jwt);
        String key = zsetPrefix + bucket(period);
        Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<String>> top =
                redis.opsForZSet().reverseRangeWithScores(key, 0, 19);

        List<Map<String, Object>> rows = new ArrayList<>();
        if (top != null) {
            for (var t : top) {
                String postId = t.getValue();
                if (postId == null) continue;
                double score = t.getScore() == null ? 0.0 : t.getScore();
                Object title = redis.opsForHash().get(postHashPrefix + postId, "title");
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("post_id", Long.parseLong(postId));
                r.put("votes", (long) score);
                r.put("title", title == null ? "" : title.toString());
                rows.add(r);
            }
        }

        return ResponseEntity.ok(Map.of(
                "data", rows,
                "meta", Map.of("period", period, "key", key)));
    }

    private static String bucket(String period) {
        // Week bucket is enough to demonstrate event-driven ranking.
        // If caller passes other values, we still return current week.
        Instant now = Instant.now();
        WeekFields wf = WeekFields.of(Locale.getDefault());
        int week = now.atZone(ZoneOffset.UTC).get(wf.weekOfWeekBasedYear());
        int year = now.atZone(ZoneOffset.UTC).get(wf.weekBasedYear());
        return year + "-W" + week;
    }
}
