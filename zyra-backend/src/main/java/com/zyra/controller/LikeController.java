package com.zyra.controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.LikeResponse;
import com.zyra.service.LikeService;

@RestController
@RequestMapping("/api/posts")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    // LIKE POST (409 if already liked)
    @PostMapping("/{id}/like")
    public ResponseEntity<LikeResponse> likePost(
            @PathVariable UUID id,
            Principal principal) {

        LikeResponse response = likeService.likePost(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(response);
    }

    // UNLIKE POST (400 if not liked) - DELETE
    @DeleteMapping("/{id}/like")
    public ResponseEntity<LikeResponse> unlikePost(
            @PathVariable UUID id,
            Principal principal) {

        LikeResponse response = likeService.unlikePost(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(response);
    }

    // UNLIKE POST (400 if not liked) - POST alternative
    @PostMapping("/{id}/unlike")
    public ResponseEntity<LikeResponse> unlikePostViaPost(
            @PathVariable UUID id,
            Principal principal) {

        LikeResponse response = likeService.unlikePost(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(response);
    }

    // TOGGLE LIKE
    @PostMapping("/{id}/toggle-like")
    public ResponseEntity<LikeResponse> toggleLike(
            @PathVariable UUID id,
            Principal principal) {

        LikeResponse response = likeService.toggleLike(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(response);
    }
}