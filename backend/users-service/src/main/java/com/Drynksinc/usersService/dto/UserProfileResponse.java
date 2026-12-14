package com.Drynksinc.usersService.dto;

import java.time.Instant;
import java.time.LocalDate;

public record UserProfileResponse(
        Long id,
        String username,
        LocalDate birthDate,
        String description,
        String profilePictureUrl,
        Instant createdAt,
        long followersCount,
        long followingCount,
        boolean isFollowing
) {
}
