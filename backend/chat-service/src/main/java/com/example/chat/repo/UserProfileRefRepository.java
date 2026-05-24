package com.example.chat.repo;

import com.example.chat.domain.UserProfileRef;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserProfileRefRepository extends JpaRepository<UserProfileRef, Long> {
    Optional<UserProfileRef> findByExternalId(String externalId);

    @Query("SELECT u FROM UserProfileRef u WHERE u.id <> :me AND (LOWER(u.displayName) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%'))) ORDER BY u.displayName ASC")
    List<UserProfileRef> searchOthers(@Param("me") long me, @Param("q") String q, Pageable pageable);

    @Query("SELECT u FROM UserProfileRef u WHERE u.id <> :me ORDER BY u.id DESC")
    List<UserProfileRef> listOthers(@Param("me") long me, Pageable pageable);
}
