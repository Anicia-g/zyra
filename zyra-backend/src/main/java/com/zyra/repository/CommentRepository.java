package com.zyra.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.zyra.entity.Comment;
import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    List<Comment> findByPostOrderByCreatedAtAsc(Post post);

    @EntityGraph(attributePaths = {"user"})
    Page<Comment> findByPost(Post post, Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Page<Comment> findByPostId(UUID postId, Pageable pageable);

    long countByPost(Post post);

    List<Comment> findByUser(User user);

    void deleteByPost(Post post);
}
