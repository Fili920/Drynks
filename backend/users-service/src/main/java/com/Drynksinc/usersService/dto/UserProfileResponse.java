package com.Drynksinc.usersService.dto;

import java.time.LocalDate;

public record UserProfileResponse(
        Long id,
        String username,
        LocalDate birthDate,
        String description,
        String profilePictureUrl,
        long followersCount,
        long followingCount,
        boolean isFollowing
) {
}
