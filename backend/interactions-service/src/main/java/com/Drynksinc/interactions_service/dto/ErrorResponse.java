package com.Drynksinc.interactions_service.dto;

public record ErrorResponse(
        int status,
        String message
) {}