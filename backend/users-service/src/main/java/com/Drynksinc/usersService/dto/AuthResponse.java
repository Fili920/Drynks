package com.Drynksinc.usersService.dto;

public record AuthResponse(
        String token,
        Long userID,
        String username
) {
}
