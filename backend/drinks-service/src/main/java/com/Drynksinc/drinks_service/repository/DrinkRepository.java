package com.Drynksinc.drinks_service.repository;

import com.Drynksinc.drinks_service.model.Drink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface DrinkRepository extends JpaRepository<Drink, Long>, JpaSpecificationExecutor<Drink> {

    @Transactional
    @Modifying
    @Query("update Drink d set d.avgRating = :avg, d.ratingCount = :count where d.id = :id")
    int updateRating(@Param("id") Long id, @Param("avg") double avg, @Param("count") int count);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Drink d set d.viewCount = d.viewCount + 1 where d.id = :id")
    int incrementViews(@Param("id") Long id);
}