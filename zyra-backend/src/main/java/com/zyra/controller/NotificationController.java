package com.zyra.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.NotificationResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // GET ALL NOTIFICATIONS (PAGINATED)
    @GetMapping
    public ResponseEntity<PagedResponse<NotificationResponse>>
            getNotifications(
                    Principal principal,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                notificationService.getNotifications(
                        principal.getName(),
                        page,
                        size
                )
        );
    }

    // GET UNREAD NOTIFICATIONS (PAGINATED)
    @GetMapping("/unread")
    public ResponseEntity<PagedResponse<NotificationResponse>>
            getUnreadNotifications(
                    Principal principal,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                notificationService.getUnreadNotifications(
                        principal.getName(),
                        page,
                        size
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