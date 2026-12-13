package com.Drynksinc.usersService.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank String username,
        @NotBlank String password,
        @NotNull LocalDate birthDate,
        String description
        ) {
}
