package com.zyra.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.CreatePostRequest;
import com.zyra.dto.PagedResponse;
import com.zyra.dto.PostResponse;
import com.zyra.dto.PostUpdateRequest;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.BadRequestException;
import com.zyra.exception.ForbiddenException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.CommentRepository;
import com.zyra.repository.LikeRepository;
import com.zyra.repository.NotificationRepository;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;
import com.zyra.util.PaginationUtils;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;

    public PostService(
            PostRepository postRepository,
            UserRepository userRepository,
            LikeRepository likeRepository,
            CommentRepository commentRepository,
            NotificationRepository notificationRepository) {

        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
    }

    // =========================
    // CREATE POST
    // =========================
    @Transactional
    public PostResponse createPost(
            String username,
            CreatePostRequest request) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        if (request.getImageUrl() == null ||
                request.getImageUrl().trim().isEmpty()) {

            throw new BadRequestException(
                    "Image URL is required");
        }

        Post post = Post.builder()
                .caption(request.getCaption() != null ? request.getCaption().trim() : null)
                .imageUrl(request.getImageUrl().trim())
                .author(user)
                .build();

        Post savedPost = postRepository.save(post);

        return mapToResponse(savedPost);
    }

    // =========================
    // GET MY POSTS (PAGINATED)
    // =========================
    public PagedResponse<PostResponse> getMyPosts(String username, int page, int size) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Post> postsPage = postRepository.findByAuthor(user, pageable);

        return PagedResponse.from(postsPage, this::mapToResponse);
    }

    // =========================
    // UPDATE POST
    // =========================
    @Transactional
    public PostResponse updatePost(
            UUID postId,
            String username,
            PostUpdateRequest request) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        // Only the owner can update
        verifyOwnership(post, user);

        // Caption validation
        if (request.getCaption() == null ||
                request.getCaption().trim().isEmpty()) {

            throw new BadRequestException(
                    "Caption cannot be empty");
        }

        post.setCaption(
                request.getCaption().trim()
        );

        // Image URL is optional during update
        if (request.getImageUrl() != null &&
                !request.getImageUrl().trim().isEmpty()) {

            post.setImageUrl(
                    request.getImageUrl().trim()
            );
        }

        Post updatedPost = postRepository.save(post);

        return mapToResponse(updatedPost);
    }

    // =========================
    // DELETE POST
    // =========================
    @Transactional
    public void deletePost(
            UUID postId,
            String username) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        // Only the owner can delete
        verifyOwnership(post, user);

        // Clean up dependent entities to prevent foreign key constraint violations
        notificationRepository.deleteByPost(post);
        likeRepository.deleteByPost(post);
        commentRepository.deleteByPost(post);

        postRepository.delete(post);
    }

    // =========================
    // OWNERSHIP CHECK
    // =========================
    private void verifyOwnership(
            Post post,
            User user) {

        if (!post.getAuthor()
                .getId()
                .equals(user.getId())) {

            throw new ForbiddenException(
                    "You can only modify your own post");
        }
    }

    // =========================
    // GET POST BY ID
    // =========================
    public PostResponse getPostById(UUID postId) {

        Post post = postRepository.findWithAuthorById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Post not found"));

        return mapToResponse(post);
    }

    // =========================
    // GET USER POSTS (PAGINATED)
    // =========================
    public PagedResponse<PostResponse> getUserPosts(
            UUID userId,
            int page,
            int size) {

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Post> postsPage = postRepository.findByAuthorId(userId, pageable);

        return PagedResponse.from(postsPage, this::mapToResponse);
    }

    // =========================
    // RESPONSE MAPPING
    // =========================
    private PostResponse mapToResponse(Post post) {

        User author = post.getAuthor();

        return PostResponse.builder()
                .id(post.getId())
                .caption(post.getCaption())
                .imageUrl(post.getImageUrl())
                .username(author.getUsername())
                .displayName(author.getDisplayName())
                .createdAt(post.getCreatedAt())
                .build();
    }
}