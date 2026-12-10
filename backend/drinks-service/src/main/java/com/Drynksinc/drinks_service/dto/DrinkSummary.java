package com.Drynksinc.drinks_service.dto;

import com.Drynksinc.drinks_service.model.*;
import java.time.Instant;

public record DrinkSummary(Long id, String title, Category category, boolean alcoholic,
                           String imageUrl, Long authorId, String authorUsername,
                           double avgRating, int ratingCount, long viewCount, Instant createdAt) {

    public static DrinkSummary from(Drink d) {
        return new DrinkSummary(d.getId(), d.getTitle(), d.getCategory(), d.isAlcoholic(),
                "/images/" + d.getImagePath(), d.getAuthorId(), d.getAuthorUsername(),
                d.getAvgRating(), d.getRatingCount(), d.getViewCount(), d.getCreatedAt());
    }
}