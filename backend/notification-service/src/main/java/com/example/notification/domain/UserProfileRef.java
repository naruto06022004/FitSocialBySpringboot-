package com.example.notification.domain;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "user_profiles", schema = "fitnet_user")
@Getter
public class UserProfileRef {
    @Id
    private Long id;

    @Column(name = "external_id", nullable = false, length = 128)
    private String externalId;
}
