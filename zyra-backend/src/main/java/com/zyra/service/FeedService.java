package com.zyra.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.zyra.dto.FeedResponse;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;

@Service
public class FeedService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public FeedService(
            PostRepository postRepository,
            UserRepository userRepository) {

        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    public List<FeedResponse> getFeed(String username) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        List<Post> posts =
                postRepository.findFeedPosts(user.getId());

        return posts.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private FeedResponse mapToResponse(Post post) {

        User author = post.getAuthor();

        return FeedResponse.builder()
                .id(post.getId())
                .caption(post.getCaption())
                .imageUrl(post.getImageUrl())
                .userId(author.getId())
                .username(author.getUsername())
                .displayName(author.getDisplayName())
                .createdAt(post.getCreatedAt())
                .build();
    }
}

