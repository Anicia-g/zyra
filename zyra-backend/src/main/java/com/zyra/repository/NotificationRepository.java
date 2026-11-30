package com.zyra.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.zyra.entity.Notification;
import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    List<Notification> findByRecipientOrderByCreatedAtDesc(
            User recipient);

    List<Notification> findByRecipientAndIsReadFalseOrderByCreatedAtDesc(
            User recipient);

    @EntityGraph(attributePaths = {"sender", "post"})
    Page<Notification> findByRecipient(
            User recipient,
            Pageable pageable);

    @EntityGraph(attributePaths = {"sender", "post"})
    Page<Notification> findByRecipientAndIsReadFalse(
            User recipient,
            Pageable pageable);

    void deleteByPost(Post post);
}
