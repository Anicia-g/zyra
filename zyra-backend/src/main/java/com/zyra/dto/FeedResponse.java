package com.zyra.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class FeedResponse {

    private UUID id;

    private String caption;

    private String imageUrl;

    private UUID userId;

    private String username;

    private String displayName;

    private LocalDateTime createdAt;
}
