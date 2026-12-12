package com.Drynksinc.interactions_service.dto;

import java.time.Instant;

public record FavoriteListResponse(
        Long id,
        String name,
        Instant createdAt
) {}