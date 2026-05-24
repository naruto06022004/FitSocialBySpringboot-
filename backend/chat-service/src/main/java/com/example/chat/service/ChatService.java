package com.example.chat.service;

import com.example.chat.domain.ChatMessage;
import com.example.chat.domain.UserProfileRef;
import com.example.chat.integration.ChatEvent;
import com.example.chat.integration.ChatKafkaPublisher;
import com.example.chat.integration.RedisAuditLogger;
import com.example.chat.repo.ChatMessageRepository;
import com.example.chat.repo.UserProfileRefRepository;
import com.example.chat.security.JwtSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    public static final int MSG_PAGE_SIZE = 30;
    public static final int CONV_SCAN = 800;
    public static final int DIRECTORY_LIMIT = 30;

    private final ChatMessageRepository messageRepository;
    private final UserProfileRefRepository profileRepository;
    private final RedisAuditLogger auditLogger;
    private final ChatKafkaPublisher kafkaPublisher;

    public long requireInternalUserId(Jwt jwt) {
        String ext = JwtSubject.subject(jwt);
        return profileRepository.findByExternalId(ext)
                .map(UserProfileRef::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
                        "Create your profile via GET /api/me once before using chat."));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listConversations(Jwt jwt) {
        long me = requireInternalUserId(jwt);
        Page<ChatMessage> page = messageRepository.pageInvolvingUser(me, PageRequest.of(0, CONV_SCAN));
        Map<Long, ChatMessage> lastByPeer = new LinkedHashMap<>();
        for (ChatMessage m : page.getContent()) {
            long peer = m.getSenderId() == me ? m.getRecipientId() : m.getSenderId();
            lastByPeer.putIfAbsent(peer, m);
        }
        if (lastByPeer.isEmpty()) {
            return List.of();
        }
        Map<Long, UserProfileRef> users = loadUsers(lastByPeer.keySet());
        Map<Long, Long> unread = unreadCounts(me, lastByPeer.keySet());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Long, ChatMessage> e : lastByPeer.entrySet()) {
            long peer = e.getKey();
            ChatMessage last = e.getValue();
            UserProfileRef p = users.get(peer);
            if (p == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("peer", userSummary(p));
            row.put("unread_count", unread.getOrDefault(peer, 0L).intValue());
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("body", last.getBody());
            lm.put("created_at", last.getCreatedAt().toString());
            row.put("last_message", lm);
            out.add(row);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> listMessages(Jwt jwt, long withUserId, int page, boolean markSeen) {
        long me = requireInternalUserId(jwt);
        if (withUserId == me) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid peer");
        }
        profileRepository.findById(withUserId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (markSeen && page == 1) {
            Instant now = Instant.now();
            int n = messageRepository.markSeenFromPeer(me, withUserId, now);
            if (n > 0) {
                auditLogger.append("CHAT_MARK_SEEN", JwtSubject.subject(jwt), Map.of("peer", withUserId, "count", n));
            }
        }
        long total = messageRepository.countBetween(me, withUserId);
        int lastPage = total == 0 ? 1 : (int) ((total + MSG_PAGE_SIZE - 1) / MSG_PAGE_SIZE);
        int p = Math.min(Math.max(page, 1), lastPage);
        var slice = messageRepository.pageBetween(me, withUserId, PageRequest.of(p - 1, MSG_PAGE_SIZE));
        List<ChatMessage> chunk = new ArrayList<>(slice.getContent());
        Collections.reverse(chunk);
        Set<Long> ids = new HashSet<>();
        for (ChatMessage m : chunk) {
            ids.add(m.getSenderId());
            ids.add(m.getRecipientId());
        }
        Map<Long, UserProfileRef> users = loadUsers(ids);
        List<Map<String, Object>> data = chunk.stream().map(m -> toMessageJson(m, users)).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("last_page", lastPage);
        meta.put("current_page", p);
        meta.put("per_page", MSG_PAGE_SIZE);
        meta.put("total", total);
        return Map.of("data", data, "meta", meta);
    }

    @Transactional
    public Map<String, Object> sendMessage(Jwt jwt, long recipientId, String body) {
        long me = requireInternalUserId(jwt);
        if (recipientId == me) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot message yourself");
        }
        String text = body == null ? "" : body.trim();
        if (text.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty body");
        }
        if (text.length() > 8000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body too long");
        }
        profileRepository.findById(recipientId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipient not found"));
        Instant now = Instant.now();
        ChatMessage saved = messageRepository.save(ChatMessage.builder()
                .senderId(me)
                .recipientId(recipientId)
                .body(text)
                .createdAt(now)
                .readAt(null)
                .build());
        auditLogger.append("CHAT_MESSAGE_SENT", JwtSubject.subject(jwt), Map.of("id", saved.getId(), "to", recipientId));
        kafkaPublisher.send(ChatEvent.builder()
                .type("CHAT_MESSAGE_SENT")
                .messageId(saved.getId())
                .senderId(me)
                .recipientId(recipientId)
                .ts(now.toEpochMilli())
                .build());
        Map<Long, UserProfileRef> users = loadUsers(Set.of(me, recipientId));
        return toMessageJson(saved, users);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> directory(Jwt jwt, String q) {
        long me = requireInternalUserId(jwt);
        String term = q == null ? "" : q.trim();
        List<UserProfileRef> rows;
        if (term.isEmpty()) {
            rows = profileRepository.listOthers(me, PageRequest.of(0, DIRECTORY_LIMIT));
        } else {
            rows = profileRepository.searchOthers(me, term, PageRequest.of(0, DIRECTORY_LIMIT));
        }
        return rows.stream().map(this::userSummary).toList();
    }

    private Map<Long, Long> unreadCounts(long me, Set<Long> peers) {
        if (peers.isEmpty()) {
            return Map.of();
        }
        List<Object[]> rows = messageRepository.countUnreadFromPeers(me, peers);
        Map<Long, Long> m = new HashMap<>();
        for (Object[] r : rows) {
            m.put(((Number) r[0]).longValue(), ((Number) r[1]).longValue());
        }
        return m;
    }

    private Map<Long, UserProfileRef> loadUsers(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return profileRepository.findAllById(ids).stream().collect(Collectors.toMap(UserProfileRef::getId, u -> u));
    }

    private Map<String, Object> userSummary(UserProfileRef u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId().intValue());
        m.put("name", u.getDisplayName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        return m;
    }

    private Map<String, Object> toMessageJson(ChatMessage m, Map<Long, UserProfileRef> users) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", m.getId().intValue());
        row.put("sender_id", m.getSenderId().intValue());
        row.put("recipient_id", m.getRecipientId().intValue());
        row.put("body", m.getBody());
        row.put("created_at", m.getCreatedAt().toString());
        row.put("read_at", m.getReadAt() != null ? m.getReadAt().toString() : null);
        UserProfileRef s = users.get(m.getSenderId());
        UserProfileRef r = users.get(m.getRecipientId());
        if (s != null) {
            row.put("sender", Map.of("name", s.getDisplayName()));
        }
        if (r != null) {
            row.put("recipient", Map.of("name", r.getDisplayName()));
        }
        return row;
    }
}
