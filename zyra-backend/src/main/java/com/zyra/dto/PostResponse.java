package com.zyra.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PostResponse {

    private UUID id;

    private String caption;

    private String imageUrl;

    private String username;

    private String displayName;

    private LocalDateTime createdAt;
}