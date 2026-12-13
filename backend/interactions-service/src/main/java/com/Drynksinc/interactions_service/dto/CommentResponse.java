package com.Drynksinc.interactions_service.dto;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long drinkId,
        Long userId,
        String username,
        String text,
        Instant createdAt
) {}