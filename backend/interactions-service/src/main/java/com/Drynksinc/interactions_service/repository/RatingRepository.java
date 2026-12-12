package com.Drynksinc.interactions_service.repository;

import com.Drynksinc.interactions_service.model.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    Optional<Rating> findByDrinkIdAndUserId(Long drinkId, Long userId);

    List<Rating> findByDrinkId(Long drinkId);

    @Query("SELECT r.stars, COUNT(r) FROM Rating r WHERE r.drinkId = :drinkId GROUP BY r.stars ORDER BY r.stars")
    List<Object[]> getRatingHistogram(Long drinkId);

    long countByDrinkId(Long drinkId);
}   