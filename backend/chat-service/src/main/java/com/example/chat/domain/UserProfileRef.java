package com.example.chat.domain;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/** Read-only view of {@code user_profiles} in the user-profile database (same MySQL server). */
@Entity
@Immutable
@Table(name = "user_profiles", schema = "fitnet_user")
@Getter
public class UserProfileRef {
    @Id
    private Long id;

    @Column(name = "external_id", nullable = false, length = 128)
    private String externalId;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, length = 64)
    private String role;
}
