package com.Drynksinc.interactions_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FavoriteListRequest(
        @NotBlank(message = "O nome da lista é obrigatório")
        @Size(max = 100, message = "O nome da lista não pode ter mais de 100 caracteres")
        String name
) {}