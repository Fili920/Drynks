package com.Drynksinc.drinks_service.security;

public record AuthUser(Long id, String username, boolean isAdult) {}