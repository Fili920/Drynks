package com.Drynksinc.usersService.repository;

import com.Drynksinc.usersService.model.Follow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FollowRepository extends JpaRepository<Follow, Long> {


    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);

    Optional<Follow> findByFollowerIdAndFollowingId(Long followerId, Long followingId);

    long countByFollowingId(Long followingId);
    long countByFollowerId(Long followerId);

    Page<Follow> findByFollowingId(Long followingId, Pageable pageable);
    Page<Follow> findByFollowerId(Long followerId, Pageable pageable);
}
