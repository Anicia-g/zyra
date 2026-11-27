package com.zyra.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.zyra.entity.NotificationType;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationResponse {

    private UUID id;

    private UUID senderId;
    private String senderUsername;
    private String senderDisplayName;

    private NotificationType type;

    private UUID postId;

    private String message;

    private boolean isRead;

    private LocalDateTime createdAt;
}