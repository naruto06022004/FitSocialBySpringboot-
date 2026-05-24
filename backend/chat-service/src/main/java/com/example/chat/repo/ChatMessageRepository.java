package com.example.chat.repo;

import com.example.chat.domain.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE (m.senderId = :a AND m.recipientId = :b) OR (m.senderId = :b AND m.recipientId = :a)")
    long countBetween(@Param("a") long a, @Param("b") long b);

    @Query("SELECT m FROM ChatMessage m WHERE (m.senderId = :a AND m.recipientId = :b) OR (m.senderId = :b AND m.recipientId = :a) ORDER BY m.id DESC")
    Page<ChatMessage> pageBetween(@Param("a") long a, @Param("b") long b, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ChatMessage m SET m.readAt = :now WHERE m.senderId = :peer AND m.recipientId = :me AND m.readAt IS NULL")
    int markSeenFromPeer(@Param("me") long me, @Param("peer") long peer, @Param("now") Instant now);

    @Query("SELECT m FROM ChatMessage m WHERE m.senderId = :me OR m.recipientId = :me ORDER BY m.id DESC")
    Page<ChatMessage> pageInvolvingUser(@Param("me") long me, Pageable pageable);

    @Query("SELECT m.senderId, COUNT(m) FROM ChatMessage m WHERE m.recipientId = :me AND m.readAt IS NULL AND m.senderId IN :peers GROUP BY m.senderId")
    List<Object[]> countUnreadFromPeers(@Param("me") long me, @Param("peers") Collection<Long> peers);
}
