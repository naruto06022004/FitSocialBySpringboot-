package com.example.notification.repo;

import com.example.notification.domain.UserProfileRef;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserProfileRefRepository extends JpaRepository<UserProfileRef, Long> {
    Optional<UserProfileRef> findByExternalId(String externalId);
}
