package com.Drynksinc.interactions_service.dto;

import java.util.Map;

public record DrinkStatsResponse(
        Long drinkId,
        long commentCount,
        Map<Integer, Long> ratingHistogram // ex: {1: 2, 2: 5, 3: 10, 4: 20, 5: 15}
) {}