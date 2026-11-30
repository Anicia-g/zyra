package com.zyra.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.CommentRequest;
import com.zyra.dto.CommentResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.entity.Comment;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.BadRequestException;
import com.zyra.exception.ForbiddenException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.CommentRepository;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;
import com.zyra.util.PaginationUtils;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final NotificationService notificationService;

    public CommentService(
            CommentRepository commentRepository,
            UserRepository userRepository,
            PostRepository postRepository,
            NotificationService notificationService) {

        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.notificationService = notificationService;
    }

    // =========================
    // ADD COMMENT
    // =========================
    @Transactional
    public CommentResponse addComment(
            String username,
            UUID postId,
            CommentRequest request) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found"));

        // Defensive validation
        if (request.getContent() == null ||
                request.getContent().trim().isEmpty()) {

            throw new BadRequestException(
                    "Comment cannot be empty");
        }

        Comment comment = Comment.builder()
                .content(request.getContent().trim())
                .user(user)
                .post(post)
                .build();

        Comment savedComment =
                commentRepository.save(comment);

        // Generate comment notification for post author (if not self-comment)
        notificationService.createCommentNotification(user, post.getAuthor(), post);

        return mapToResponse(savedComment);
    }

    // =========================
    // GET COMMENTS (PAGINATED)
    // =========================
    public PagedResponse<CommentResponse> getComments(
            UUID postId,
            int page,
            int size) {

        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post not found");
        }

        Sort commentSort = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
        Pageable pageable = PaginationUtils.createPageRequest(page, size, commentSort);

        Page<Comment> commentsPage = commentRepository.findByPostId(postId, pageable);

        return PagedResponse.from(commentsPage, this::mapToResponse);
    }

    // =========================
    // DELETE COMMENT
    // =========================
    @Transactional
    public void deleteComment(
            String username,
            UUID postId,
            UUID commentId) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found"));

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Comment not found"));

        // Make sure the comment belongs to the URL's post
        if (!comment.getPost()
                .getId()
                .equals(postId)) {

            throw new BadRequestException(
                    "Comment does not belong to this post");
        }

        // Only comment owner can delete it
        if (!comment.getUser()
                .getId()
                .equals(user.getId())) {

            throw new ForbiddenException(
                    "You are not allowed to delete this comment");
        }

        commentRepository.delete(comment);
    }

    // =========================
    // RESPONSE MAPPING
    // =========================
    private CommentResponse mapToResponse(
            Comment comment) {

        User user = comment.getUser();

        return CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .userId(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .postId(comment.getPost().getId())
                .createdAt(comment.getCreatedAt())
                .build();
    }
}