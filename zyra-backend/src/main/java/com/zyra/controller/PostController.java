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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.CreatePostRequest;
import com.zyra.dto.PagedResponse;
import com.zyra.dto.PostResponse;
import com.zyra.dto.PostUpdateRequest;
import com.zyra.service.PostService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    // =========================
    // CREATE POST
    // =========================
    @PostMapping
    public ResponseEntity<PostResponse> createPost(
            Principal principal,
            @Valid @RequestBody CreatePostRequest request) {

        PostResponse response = postService.createPost(
                principal.getName(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // =========================
    // GET MY POSTS (PAGINATED)
    // =========================
    @GetMapping("/me")
    public ResponseEntity<PagedResponse<PostResponse>> getMyPosts(
            Principal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                postService.getMyPosts(
                        principal.getName(),
                        page,
                        size
                )
        );
    }

    // =========================
    // GET POST BY ID
    // =========================
    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getPostById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                postService.getPostById(id)
        );
    }

    // =========================
    // UPDATE POST
    // =========================
    @PutMapping("/{id}")
    public ResponseEntity<PostResponse> updatePost(
            @PathVariable UUID id,
            Principal principal,
            @Valid @RequestBody PostUpdateRequest request) {

        PostResponse response = postService.updatePost(
                id,
                principal.getName(),
                request
        );

        return ResponseEntity.ok(response);
    }

    // =========================
    // DELETE POST
    // =========================
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePost(
            @PathVariable UUID id,
            Principal principal) {

        postService.deletePost(
                id,
                principal.getName()
        );

        return ResponseEntity.ok(
                "Post deleted successfully"
        );
    }
}