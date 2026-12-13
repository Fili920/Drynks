package com.Drynksinc.usersService.dto;

public record ErrorResponse(
        String code,
        String message
) {
}
