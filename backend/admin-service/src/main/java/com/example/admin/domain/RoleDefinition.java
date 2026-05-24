package com.example.admin.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "admin_roles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_key", nullable = false, unique = true, length = 64)
    private String roleKey;

    @Column(nullable = false, length = 255)
    private String label;

    @Column(name = "permissions_json", nullable = false, columnDefinition = "TEXT")
    private String permissionsJson;
}
