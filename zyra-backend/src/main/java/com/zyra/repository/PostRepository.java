package com.zyra.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface PostRepository extends JpaRepository<Post, UUID> {

    List<Post> findByAuthor(User author);

    List<Post> findByAuthorOrderByCreatedAtDesc(User author);

    long countByAuthor(User author);

    @EntityGraph(attributePaths = {"author"})
    Optional<Post> findWithAuthorById(UUID id);

    @EntityGraph(attributePaths = {"author"})
    Page<Post> findByAuthorId(UUID authorId, Pageable pageable);

    @Query("""
    SELECT p
    FROM Post p
    WHERE p.author.id = :userId
       OR p.author.id IN (
           SELECT f.following.id
           FROM Follow f
           WHERE f.follower.id = :userId
       )
    ORDER BY p.createdAt DESC
    """)
    List<Post> findFeedPosts(@Param("userId") UUID userId);

}