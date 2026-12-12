package com.Drynksinc.interactions_service.dto;

import java.time.Instant;

public record ShareResponse(
        Long id,
        Long fromUserId,
        Long toUserId,
        Long drinkId,
        String message,
        boolean read,
        Instant createdAt
) {}