package com.zyra.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class FollowResponse {

    private UUID id;

    private UUID followerId;
    private String followerUsername;
    private String followerDisplayName;

    private UUID followingId;
    private String followingUsername;
    private String followingDisplayName;
}
