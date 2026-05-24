package com.example.gymlocation.integration;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class GymEvent {
    private String type;
    private Long gymId;
    private String actor;
    private long ts;
}
