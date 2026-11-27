package com.zyra.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface PostRepository extends JpaRepository<Post, UUID> {

    List<Post> findByAuthor(User author);

    List<Post> findByAuthorOrderByCreatedAtDesc(User author);

    long countByAuthor(User author);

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