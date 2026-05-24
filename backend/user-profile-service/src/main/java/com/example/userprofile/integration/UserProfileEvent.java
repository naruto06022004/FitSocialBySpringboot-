package com.example.userprofile.integration;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileEvent {

    private String type;
    private String externalId;
    private Long internalId;
    private String displayName;
    private String email;
    private String role;
    private long timestampEpochMillis;
}
