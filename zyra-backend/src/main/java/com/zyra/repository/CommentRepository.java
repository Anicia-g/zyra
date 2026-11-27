package com.zyra.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.zyra.entity.Comment;
import com.zyra.entity.Post;
import com.zyra.entity.User;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    List<Comment> findByPostOrderByCreatedAtAsc(Post post);

    long countByPost(Post post);

    List<Comment> findByUser(User user);

    void deleteByPost(Post post);
}