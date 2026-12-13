package com.Drynksinc.usersService.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 256, message = "A descrição não pode ter mais de 255 caracteres")
        String description
) {
}
