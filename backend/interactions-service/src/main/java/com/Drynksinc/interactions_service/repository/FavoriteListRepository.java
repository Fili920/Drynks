package com.Drynksinc.interactions_service.repository;

import com.Drynksinc.interactions_service.model.FavoriteList;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavoriteListRepository extends JpaRepository<FavoriteList, Long> {
    List<FavoriteList> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<FavoriteList> findByIdAndUserId(Long id, Long userId);
}