package com.zyra.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class UserProfileResponse {

    private UUID id;

    private String username;

    private String displayName;

    private String bio;

    private String profilePictureUrl;

    private long followersCount;

    private long followingCount;

    private long postsCount;
}