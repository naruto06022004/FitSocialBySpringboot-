package com.example.gymlocation.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "gyms")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Gym {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String name;
    private String address;
    private Double latitude;
    private Double longitude;
    @Column(nullable = false) private Instant createdAt;
}
