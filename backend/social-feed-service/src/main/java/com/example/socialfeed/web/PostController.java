package com.example.socialfeed.web;

import com.example.socialfeed.service.FeedService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final FeedService feedService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@RequestParam(required = false) String kind) {
        List<Map<String, Object>> data = feedService.listPosts(kind);
        return ResponseEntity.ok(Map.of("data", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> one(@PathVariable long id) {
        return ResponseEntity.ok(Map.of("data", feedService.getPost(id)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreatePostBody body) {
        return ResponseEntity.ok(Map.of("data", feedService.createPost(jwt, body)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdatePostBody body) {
        return ResponseEntity.ok(Map.of("data", feedService.updatePost(id, jwt, body)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        feedService.deletePost(id, jwt);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/comments")
    public ResponseEntity<Map<String, Object>> comments(@PathVariable long id) {
        return ResponseEntity.ok(Map.of("data", feedService.listComments(id)));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<Map<String, Object>> addComment(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CommentBody body) {
        return ResponseEntity.ok(Map.of("data", feedService.addComment(id, jwt, body)));
    }

    @PostMapping("/{id}/rating")
    public ResponseEntity<Map<String, Object>> rate(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RatingBody body) {
        return ResponseEntity.ok(Map.of("data", feedService.ratePost(id, jwt, body)));
    }
}
