package com.Drynksinc.drinks_service.dto;

import com.Drynksinc.drinks_service.model.*;
import java.time.Instant;



public record DrinkDetail(Long id, String title, Category category, boolean alcoholic,
                          String imageUrl, Long authorId, String authorUsername,
                          double avgRating, int ratingCount, long viewCount, Instant createdAt,
                          String description, String ingredients, String steps,
                          Double latitude, Double longitude) {

    public static DrinkDetail from(Drink d) {
        return new DrinkDetail(d.getId(), d.getTitle(), d.getCategory(), d.isAlcoholic(),
                "/images/" + d.getImagePath(), d.getAuthorId(), d.getAuthorUsername(),
                d.getAvgRating(), d.getRatingCount(), d.getViewCount(), d.getCreatedAt(),
                d.getDescription(), d.getIngredients(), d.getSteps(),
                d.getLatitude(), d.getLongitude());
    }
}