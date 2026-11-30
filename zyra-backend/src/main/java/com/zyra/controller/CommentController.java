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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.CommentRequest;
import com.zyra.dto.CommentResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.service.CommentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/posts")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    // =========================
    // ADD COMMENT
    // =========================
    @PostMapping("/{postId}/comments")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable UUID postId,
            @Valid @RequestBody CommentRequest request,
            Principal principal) {

        CommentResponse response = commentService.addComment(
                principal.getName(),
                postId,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // =========================
    // GET COMMENTS (PAGINATED)
    // =========================
    @GetMapping("/{postId}/comments")
    public ResponseEntity<PagedResponse<CommentResponse>> getComments(
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                commentService.getComments(postId, page, size)
        );
    }

    // =========================
    // DELETE COMMENT
    // =========================
    @DeleteMapping("/{postId}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable UUID postId,
            @PathVariable UUID commentId,
            Principal principal) {

        commentService.deleteComment(
                principal.getName(),
                postId,
                commentId
        );

        return ResponseEntity.noContent().build();
    }
}