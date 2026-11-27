package com.zyra.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.LikeResponse;
import com.zyra.entity.Like;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.BadRequestException;
import com.zyra.exception.ConflictException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.LikeRepository;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;

@Service
public class LikeService {

    private final LikeRepository likeRepository;
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final NotificationService notificationService;

    public LikeService(
            LikeRepository likeRepository,
            UserRepository userRepository,
            PostRepository postRepository,
            NotificationService notificationService) {

        this.likeRepository = likeRepository;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.notificationService = notificationService;
    }

    // =========================
    // LIKE POST
    // =========================
    @Transactional
    public LikeResponse likePost(String username, UUID postId) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Post not found"));

        if (likeRepository.existsByUserAndPost(user, post)) {
            throw new ConflictException("You have already liked this post");
        }

        Like like = Like.builder()
                .user(user)
                .post(post)
                .build();

        likeRepository.save(like);

        // Generate like notification for post author (if not self-like)
        notificationService.createLikeNotification(user, post.getAuthor(), post);

        return new LikeResponse(
                true,
                likeRepository.countByPost(post)
        );
    }

    // =========================
    // UNLIKE POST
    // =========================
    @Transactional
    public LikeResponse unlikePost(String username, UUID postId) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Post not found"));

        Like existingLike = likeRepository.findByUserAndPost(user, post)
                .orElseThrow(() ->
                        new BadRequestException("You have not liked this post"));

        likeRepository.delete(existingLike);

        return new LikeResponse(
                false,
                likeRepository.countByPost(post)
        );
    }

    // =========================
    // TOGGLE LIKE
    // =========================
    @Transactional
    public LikeResponse toggleLike(String username, UUID postId) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Post not found"));

        var existingLike = likeRepository.findByUserAndPost(user, post);

        if (existingLike.isPresent()) {
            likeRepository.delete(existingLike.get());

            return new LikeResponse(
                    false,
                    likeRepository.countByPost(post)
            );
        }

        Like like = Like.builder()
                .user(user)
                .post(post)
                .build();

        likeRepository.save(like);

        // Generate like notification for post author (if not self-like)
        notificationService.createLikeNotification(user, post.getAuthor(), post);

        return new LikeResponse(
                true,
                likeRepository.countByPost(post)
        );
    }
}