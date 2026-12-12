package com.Drynksinc.interactions_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RatingRequest(
        @Min(value = 1, message = "A avaliação mínima é 1 estrela")
        @Max(value = 5, message = "A avaliação máxima é 5 estrelas")
        int stars
) {}