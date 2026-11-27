package com.zyra.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CommentResponse {

    private UUID id;
    private String content;

    private UUID userId;
    private String username;
    private String displayName;

    private UUID postId;
    private LocalDateTime createdAt;
}