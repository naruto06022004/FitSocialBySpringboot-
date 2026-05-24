package com.example.admin.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "admin_user_extra")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserExtra {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "avatar_url", length = 2000)
    private String avatarUrl;

    @Column(length = 4000)
    private String bio;

    @Column(name = "gym_name", length = 255)
    private String gymName;
}
