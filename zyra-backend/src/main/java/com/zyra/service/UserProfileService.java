package com.zyra.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zyra.dto.ProfileResponse;
import com.zyra.dto.ProfileUpdateRequest;
import com.zyra.dto.UserProfileResponse;
import com.zyra.entity.User;
import com.zyra.exception.ForbiddenException;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.FollowRepository;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final PostRepository postRepository;

    public UserProfileService(
            UserRepository userRepository,
            FollowRepository followRepository,
            PostRepository postRepository) {

        this.userRepository = userRepository;
        this.followRepository = followRepository;
        this.postRepository = postRepository;
    }

    // GET SELF PROFILE (FULL PRIVATE PROFILE WITH SOCIAL METRICS)
    public ProfileResponse getSelfProfile(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        long followersCount =
                followRepository.countByFollowing(user);

        long followingCount =
                followRepository.countByFollower(user);

        long postsCount =
                postRepository.countByAuthor(user);

        return ProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .bio(user.getBio())
                .profilePictureUrl(user.getProfilePictureUrl())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .followersCount(followersCount)
                .followingCount(followingCount)
                .postsCount(postsCount)
                .build();
    }

    // GET PUBLIC PROFILE
    public UserProfileResponse getProfile(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        long followersCount =
                followRepository.countByFollowing(user);

        long followingCount =
                followRepository.countByFollower(user);

        long postsCount =
                postRepository.countByAuthor(user);

        return mapToProfileResponse(
                user,
                followersCount,
                followingCount,
                postsCount
        );
    }

    // UPDATE PROFILE
    @Transactional
    public UserProfileResponse updateProfile(
            UUID userId,
            String username,
            ProfileUpdateRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        // Make sure the logged-in user owns this profile
        if (!user.getUsername().equals(username)) {
            throw new ForbiddenException(
                    "You can only update your own profile"
            );
        }

        if (request.getDisplayName() != null) {
            user.setDisplayName(
                    request.getDisplayName().trim()
            );
        }

        if (request.getBio() != null) {
            user.setBio(
                    request.getBio().trim()
            );
        }

        if (request.getProfilePictureUrl() != null) {
            user.setProfilePictureUrl(
                    request.getProfilePictureUrl().trim()
            );
        }

        User updatedUser = userRepository.save(user);

        long followersCount =
                followRepository.countByFollowing(updatedUser);

        long followingCount =
                followRepository.countByFollower(updatedUser);

        long postsCount =
                postRepository.countByAuthor(updatedUser);

        return mapToProfileResponse(
                updatedUser,
                followersCount,
                followingCount,
                postsCount
        );
    }

    // RESPONSE MAPPING
    private UserProfileResponse mapToProfileResponse(
            User user,
            long followersCount,
            long followingCount,
            long postsCount) {

        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .bio(user.getBio())
                .profilePictureUrl(user.getProfilePictureUrl())
                .followersCount(followersCount)
                .followingCount(followingCount)
                .postsCount(postsCount)
                .build();
    }
}
