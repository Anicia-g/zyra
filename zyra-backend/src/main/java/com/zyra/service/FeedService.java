package com.zyra.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.zyra.dto.FeedResponse;
import com.zyra.dto.PagedResponse;
import com.zyra.entity.Post;
import com.zyra.entity.User;
import com.zyra.exception.ResourceNotFoundException;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;
import com.zyra.util.PaginationUtils;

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

    public PagedResponse<FeedResponse> getFeed(String username, int page, int size) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<Post> posts = postRepository.findFeedPosts(user.getId(), pageable);

        return PagedResponse.from(posts, this::mapToResponse);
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
