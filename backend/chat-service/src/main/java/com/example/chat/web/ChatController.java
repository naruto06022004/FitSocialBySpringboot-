package com.example.chat.web;

import com.example.chat.service.ChatService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/api/chat/conversations")
    public ResponseEntity<Map<String, Object>> conversations(@AuthenticationPrincipal Jwt jwt) {
        List<Map<String, Object>> data = chatService.listConversations(jwt);
        return ResponseEntity.ok(Map.of("data", data));
    }

    @GetMapping("/api/chat/messages")
    public ResponseEntity<Map<String, Object>> messages(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("with_user_id") long withUserId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "mark_seen", required = false) String markSeen) {
        boolean seen = "1".equals(markSeen) || "true".equalsIgnoreCase(markSeen);
        return ResponseEntity.ok(chatService.listMessages(jwt, withUserId, page, seen));
    }

    @PostMapping("/api/chat/messages")
    public ResponseEntity<Map<String, Object>> send(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody SendBody body) {
        if (body == null || body.getRecipientId() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "recipient_id required"));
        }
        Map<String, Object> data = chatService.sendMessage(jwt, body.getRecipientId(), body.getBody());
        return ResponseEntity.ok(Map.of("data", data));
    }

    @GetMapping("/api/chat/directory")
    public ResponseEntity<Map<String, Object>> directory(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "q", defaultValue = "") String q) {
        return ResponseEntity.ok(Map.of("data", chatService.directory(jwt, q)));
    }

    @Data
    public static class SendBody {
        private Long recipientId;
        private String body;
    }
}
