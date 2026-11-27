package com.zyra.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.zyra.entity.Like;
import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface LikeRepository extends JpaRepository<Like, UUID> {

    boolean existsByUserAndPost(User user, Post post);

    Optional<Like> findByUserAndPost(User user, Post post);

    long countByPost(Post post);

    void deleteByPost(Post post);
}

