package com.zyra.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.ProfileUpdateRequest;
import com.zyra.dto.UserProfileResponse;
import com.zyra.dto.UserSearchResponse;
import com.zyra.service.UserProfileService;
import com.zyra.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final UserService userService;

    public UserProfileController(
            UserProfileService userProfileService,
            UserService userService) {

        this.userProfileService = userProfileService;
        this.userService = userService;
    }

    // GET USER PROFILE
    @GetMapping("/{userId}/profile")
    public ResponseEntity<UserProfileResponse> getProfile(
            @PathVariable UUID userId) {

        return ResponseEntity.ok(
                userProfileService.getProfile(userId)
        );
    }

    // UPDATE USER PROFILE
    @PutMapping("/{userId}/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @PathVariable UUID userId,
            Principal principal,
            @Valid @RequestBody ProfileUpdateRequest request) {

        return ResponseEntity.ok(
                userProfileService.updateProfile(userId, principal.getName(), request)
        );
    }

    // SEARCH USERS
    @GetMapping("/search")
    public ResponseEntity<List<UserSearchResponse>> searchUsers(
            @RequestParam(required = false, defaultValue = "") String username) {

        return ResponseEntity.ok(
                userService.searchUsers(username)
        );
    }
}