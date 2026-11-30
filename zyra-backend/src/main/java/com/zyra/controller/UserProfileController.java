package com.zyra.controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.PagedResponse;
import com.zyra.dto.PostResponse;
import com.zyra.dto.ProfileResponse;
import com.zyra.dto.ProfileUpdateRequest;
import com.zyra.dto.UserProfileResponse;
import com.zyra.dto.UserSearchResponse;
import com.zyra.service.PostService;
import com.zyra.service.UserProfileService;
import com.zyra.service.UserService;

import jakarta.validation.Valid;

@RestController
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final UserService userService;
    private final PostService postService;

    public UserProfileController(
            UserProfileService userProfileService,
            UserService userService,
            PostService postService) {

        this.userProfileService = userProfileService;
        this.userService = userService;
        this.postService = postService;
    }

    // GET SELF PROFILE (PRIVATE PROFILE WITH SOCIAL METRICS)
    @GetMapping("/api/profile")
    public ResponseEntity<ProfileResponse> getSelfProfile(Principal principal) {

        return ResponseEntity.ok(
                userProfileService.getSelfProfile(principal.getName()));
    }

    // GET USER POSTS (PAGINATED)
    @GetMapping("/api/users/{userId}/posts")
    public ResponseEntity<PagedResponse<PostResponse>> getUserPosts(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                postService.getUserPosts(userId, page, size));
    }

    // GET USER PUBLIC PROFILE
    @GetMapping("/api/users/{userId}/profile")
    public ResponseEntity<UserProfileResponse> getProfile(
            @PathVariable UUID userId) {

        return ResponseEntity.ok(
                userProfileService.getProfile(userId));
    }

    // UPDATE USER PROFILE (OWNER ONLY)
    @PutMapping("/api/users/{userId}/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @PathVariable UUID userId,
            Principal principal,
            @Valid @RequestBody ProfileUpdateRequest request) {

        return ResponseEntity.ok(
                userProfileService.updateProfile(userId, principal.getName(), request));
    }

    // SEARCH USERS (PAGINATED)
    @GetMapping("/api/users/search")
    public ResponseEntity<PagedResponse<UserSearchResponse>> searchUsers(
            @RequestParam(required = false, defaultValue = "") String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                userService.searchUsers(username, page, size));
    }
}
