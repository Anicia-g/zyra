package com.zyra.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.FollowResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.entity.Follow;
import com.zyra.entity.User;
import com.zyra.exception.BadRequestException;
import com.zyra.exception.ConflictException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.FollowRepository;
import com.zyra.repository.UserRepository;
import com.zyra.util.PaginationUtils;

@Service
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FollowService(
            FollowRepository followRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.followRepository = followRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =========================
    // FOLLOW USER
    // =========================
    @Transactional
    public FollowResponse followUser(
            String followerUsername,
            UUID followingId) {

        User follower = userRepository.findByUsername(followerUsername)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        User following = userRepository.findById(followingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        // Prevent following yourself
        if (follower.getId().equals(following.getId())) {
            throw new BadRequestException("You cannot follow yourself");
        }

        // Prevent duplicate follow
        if (followRepository.existsByFollowerAndFollowing(
                follower,
                following)) {

            throw new ConflictException(
                    "You already follow this user");
        }

        Follow follow = Follow.builder()
                .follower(follower)
                .following(following)
                .build();

        Follow savedFollow = followRepository.save(follow);

        // Create notification for the user being followed
        notificationService.createFollowNotification(
                follower,
                following
        );

        return mapToResponse(savedFollow);
    }

    // =========================
    // UNFOLLOW USER
    // =========================
    @Transactional
    public void unfollowUser(
            String followerUsername,
            UUID followingId) {

        User follower = userRepository.findByUsername(followerUsername)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        User following = userRepository.findById(followingId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (!followRepository.existsByFollowerAndFollowing(
                follower,
                following)) {

            throw new BadRequestException(
                    "You are not following this user");
        }

        followRepository.deleteByFollowerAndFollowing(
                follower,
                following
        );
    }

    // =========================
    // GET FOLLOWERS (PAGINATED)
    // =========================
    public PagedResponse<FollowResponse> getFollowers(UUID userId, int page, int size) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Follow> followPage = followRepository.findByFollowing(user, pageable);

        return PagedResponse.from(followPage, this::mapToResponse);
    }

    // =========================
    // GET FOLLOWING (PAGINATED)
    // =========================
    public PagedResponse<FollowResponse> getFollowing(UUID userId, int page, int size) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Follow> followPage = followRepository.findByFollower(user, pageable);

        return PagedResponse.from(followPage, this::mapToResponse);
    }

    // =========================
    // RESPONSE MAPPING
    // =========================
    private FollowResponse mapToResponse(Follow follow) {

        User follower = follow.getFollower();
        User following = follow.getFollowing();

        return FollowResponse.builder()
                .id(follow.getId())

                .followerId(follower.getId())
                .followerUsername(follower.getUsername())
                .followerDisplayName(follower.getDisplayName())

                .followingId(following.getId())
                .followingUsername(following.getUsername())
                .followingDisplayName(following.getDisplayName())

                .build();
    }
}