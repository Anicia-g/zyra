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

import com.zyra.dto.PagedResponse;
import com.zyra.dto.PostResponse;
import com.zyra.dto.ProfileUpdateRequest;
import com.zyra.dto.UserProfileResponse;
import com.zyra.dto.UserSearchResponse;
import com.zyra.service.PostService;
import com.zyra.service.UserProfileService;
import com.zyra.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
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

        // GET USER POSTS (PAGINATED)
        @GetMapping("/{userId}/posts")
        public ResponseEntity<PagedResponse<PostResponse>> getUserPosts(
                        @PathVariable UUID userId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {

                return ResponseEntity.ok(
                                postService.getUserPosts(userId, page, size));
        }

        // GET USER PROFILE
        @GetMapping("/{userId}/profile")
        public ResponseEntity<UserProfileResponse> getProfile(
                        @PathVariable UUID userId) {

                return ResponseEntity.ok(
                                userProfileService.getProfile(userId));
        }

        // UPDATE USER PROFILE
        @PutMapping("/{userId}/profile")
        public ResponseEntity<UserProfileResponse> updateProfile(
                        @PathVariable UUID userId,
                        Principal principal,
                        @Valid @RequestBody ProfileUpdateRequest request) {

                return ResponseEntity.ok(
                                userProfileService.updateProfile(userId, principal.getName(), request));
        }

        // SEARCH USERS
        @GetMapping("/search")
        public ResponseEntity<List<UserSearchResponse>> searchUsers(
                        @RequestParam(required = false, defaultValue = "") String username) {

                return ResponseEntity.ok(
                                userService.searchUsers(username));
        }
}
