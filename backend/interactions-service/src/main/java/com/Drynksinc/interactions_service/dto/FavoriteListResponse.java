package com.Drynksinc.interactions_service.dto;

import java.time.Instant;
import java.util.List;

public record FavoriteListResponse(
        Long id,
        String name,
        Instant createdAt,
        List<Long> drinkIds
) {}