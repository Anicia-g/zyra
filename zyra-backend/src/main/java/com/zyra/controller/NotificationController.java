package com.zyra.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.NotificationResponse;
import com.zyra.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // GET ALL NOTIFICATIONS
    @GetMapping
    public ResponseEntity<List<NotificationResponse>>
            getNotifications(Principal principal) {

        return ResponseEntity.ok(
                notificationService.getNotifications(
                        principal.getName()
                )
        );
    }

    // GET UNREAD NOTIFICATIONS
    @GetMapping("/unread")
    public ResponseEntity<List<NotificationResponse>>
            getUnreadNotifications(Principal principal) {

        return ResponseEntity.ok(
                notificationService.getUnreadNotifications(
                        principal.getName()
                )
        );
    }

    // MARK ONE AS READ
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<String> markAsRead(
            @PathVariable UUID notificationId,
            Principal principal) {

        notificationService.markAsRead(
                notificationId,
                principal.getName()
        );

        return ResponseEntity.ok(
                "Notification marked as read"
        );
    }

    // MARK ALL AS READ
    @PutMapping("/read-all")
    public ResponseEntity<String> markAllAsRead(
            Principal principal) {

        notificationService.markAllAsRead(
                principal.getName()
        );

        return ResponseEntity.ok(
                "All notifications marked as read"
        );
    }
}