package com.zyra.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.NotificationResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.entity.Notification;
import com.zyra.entity.NotificationType;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.ForbiddenException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.NotificationRepository;
import com.zyra.repository.UserRepository;
import com.zyra.util.PaginationUtils;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // GET ALL NOTIFICATIONS (PAGINATED)
    public PagedResponse<NotificationResponse> getNotifications(
            String username,
            int page,
            int size) {

        User recipient = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Notification> notificationPage =
                notificationRepository.findByRecipient(recipient, pageable);

        return PagedResponse.from(notificationPage, this::mapToResponse);
    }

    // GET UNREAD NOTIFICATIONS (PAGINATED)
    public PagedResponse<NotificationResponse> getUnreadNotifications(
            String username,
            int page,
            int size) {

        User recipient = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Notification> notificationPage =
                notificationRepository.findByRecipientAndIsReadFalse(recipient, pageable);

        return PagedResponse.from(notificationPage, this::mapToResponse);
    }

    // MARK ONE NOTIFICATION AS READ
    @Transactional
    public void markAsRead(
            UUID notificationId,
            String username) {

        User recipient = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Notification notification =
                notificationRepository.findById(notificationId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Notification not found"));

        // Make sure this notification belongs to the
        // currently logged-in user
        if (!notification.getRecipient()
                .getId()
                .equals(recipient.getId())) {

            throw new ForbiddenException(
                    "You cannot modify this notification");
        }

        notification.setRead(true);

        notificationRepository.save(notification);
    }

    // MARK ALL NOTIFICATIONS AS READ
    @Transactional
    public void markAllAsRead(String username) {

        User recipient = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        List<Notification> notifications =
                notificationRepository
                        .findByRecipientOrderByCreatedAtDesc(
                                recipient);

        for (Notification notification : notifications) {
            notification.setRead(true);
        }

        notificationRepository.saveAll(notifications);
    }

    // CREATE FOLLOW NOTIFICATION
    public void createFollowNotification(
            User sender,
            User recipient) {

        // Don't notify yourself
        if (sender.getId().equals(recipient.getId())) {
            return;
        }

        Notification notification = Notification.builder()
                .recipient(recipient)
                .sender(sender)
                .type(NotificationType.FOLLOW)
                .message(
                        sender.getDisplayName()
                                + " started following you")
                .build();

        notificationRepository.save(notification);
    }

    // CREATE LIKE NOTIFICATION
    public void createLikeNotification(
            User sender,
            User recipient,
            Post post) {

        // Don't notify yourself
        if (sender.getId().equals(recipient.getId())) {
            return;
        }

        Notification notification = Notification.builder()
                .recipient(recipient)
                .sender(sender)
                .type(NotificationType.LIKE)
                .post(post)
                .message(
                        sender.getDisplayName()
                                + " liked your post")
                .build();

        notificationRepository.save(notification);
    }

    // CREATE COMMENT NOTIFICATION
    public void createCommentNotification(
            User sender,
            User recipient,
            Post post) {

        // Don't notify yourself
        if (sender.getId().equals(recipient.getId())) {
            return;
        }

        Notification notification = Notification.builder()
                .recipient(recipient)
                .sender(sender)
                .type(NotificationType.COMMENT)
                .post(post)
                .message(
                        sender.getDisplayName()
                                + " commented on your post")
                .build();

        notificationRepository.save(notification);
    }

    // RESPONSE MAPPING
    private NotificationResponse mapToResponse(
            Notification notification) {

        User sender = notification.getSender();

        return NotificationResponse.builder()
                .id(notification.getId())

                .senderId(sender.getId())
                .senderUsername(sender.getUsername())
                .senderDisplayName(sender.getDisplayName())

                .type(notification.getType())

                .postId(
                        notification.getPost() != null
                                ? notification.getPost().getId()
                                : null
                )

                .message(notification.getMessage())
                .isRead(notification.isRead())
                .createdAt(notification.getCreatedAt())

                .build();
    }
}