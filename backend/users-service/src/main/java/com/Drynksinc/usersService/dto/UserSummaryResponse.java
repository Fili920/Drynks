package com.Drynksinc.usersService.dto;


public record UserSummaryResponse(
        Long id,
        String username,
        String avatarUrl
) {}