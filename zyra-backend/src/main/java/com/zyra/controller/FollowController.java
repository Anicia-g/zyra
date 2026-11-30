package com.zyra.controller;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.FollowResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.service.FollowService;

@RestController
@RequestMapping("/api/users")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    // FOLLOW USER
    @PostMapping("/{userId}/follow")
    public ResponseEntity<FollowResponse> followUser(
            @PathVariable UUID userId,
            Principal principal) {

        FollowResponse response = followService.followUser(
                principal.getName(),
                userId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // UNFOLLOW USER
    @DeleteMapping("/{userId}/follow")
    public ResponseEntity<Void> unfollowUser(
            @PathVariable UUID userId,
            Principal principal) {

        followService.unfollowUser(
                principal.getName(),
                userId
        );

        return ResponseEntity.noContent().build();
    }

    // GET FOLLOWERS (PAGINATED)
    @GetMapping("/{userId}/followers")
    public ResponseEntity<PagedResponse<FollowResponse>> getFollowers(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                followService.getFollowers(userId, page, size)
        );
    }

    // GET FOLLOWING (PAGINATED)
    @GetMapping("/{userId}/following")
    public ResponseEntity<PagedResponse<FollowResponse>> getFollowing(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                followService.getFollowing(userId, page, size)
        );
    }
}
