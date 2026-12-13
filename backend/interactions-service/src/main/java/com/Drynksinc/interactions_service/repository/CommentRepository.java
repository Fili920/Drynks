package com.Drynksinc.interactions_service.repository;

import com.Drynksinc.interactions_service.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByDrinkIdOrderByCreatedAtDesc(Long drinkId);
    long countByDrinkId(Long drinkId);
}