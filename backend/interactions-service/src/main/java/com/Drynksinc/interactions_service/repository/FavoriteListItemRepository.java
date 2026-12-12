package com.Drynksinc.interactions_service.repository;

import com.Drynksinc.interactions_service.model.FavoriteListItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavoriteListItemRepository extends JpaRepository<FavoriteListItem, Long> {
    List<FavoriteListItem> findByListIdOrderByAddedAtDesc(Long listId);
    Optional<FavoriteListItem> findByListIdAndDrinkId(Long listId, Long drinkId);
    void deleteByListIdAndDrinkId(Long listId, Long drinkId);
}