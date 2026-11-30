package com.zyra.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.zyra.entity.Follow;
import com.zyra.entity.User;

public interface FollowRepository extends JpaRepository<Follow, UUID> {

    Optional<Follow> findByFollowerAndFollowing(
            User follower,
            User following
    );

    List<Follow> findByFollower(User follower);

    List<Follow> findByFollowing(User following);

    @EntityGraph(attributePaths = {"follower", "following"})
    Page<Follow> findByFollowing(User following, Pageable pageable);

    @EntityGraph(attributePaths = {"follower", "following"})
    Page<Follow> findByFollower(User follower, Pageable pageable);

    long countByFollower(User follower);

    long countByFollowing(User following);

    boolean existsByFollowerAndFollowing(
            User follower,
            User following
    );

    void deleteByFollowerAndFollowing(
            User follower,
            User following
    );
}
