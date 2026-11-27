package com.zyra.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.zyra.entity.UserStatus;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProfileResponse {

    private UUID id;
    private String username;
    private String email;
    private String displayName;
    private String bio;
    private String profilePictureUrl;
    private UserStatus status;
    private LocalDateTime createdAt;
}