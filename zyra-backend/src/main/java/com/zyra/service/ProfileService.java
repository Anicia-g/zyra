package com.zyra.service;

import org.springframework.stereotype.Service;

import com.zyra.dto.ProfileResponse;
import com.zyra.entity.User;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.UserRepository;

@Service
public class ProfileService {

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public ProfileResponse getProfile(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return ProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .bio(user.getBio())
                .profilePictureUrl(user.getProfilePictureUrl())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}