package com.zyra.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zyra.dto.FeedResponse;
import com.zyra.service.FeedService;

@RestController
@RequestMapping("/api/feed")
public class FeedController {

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping
    public ResponseEntity<List<FeedResponse>> getFeed(
            Principal principal) {

        return ResponseEntity.ok(
                feedService.getFeed(principal.getName())
        );
    }
}