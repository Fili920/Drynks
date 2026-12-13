package com.Drynksinc.interactions_service.dto;

import jakarta.validation.constraints.NotNull;

public record AddItemRequest(
        @NotNull(message = "O drinkId é obrigatório")
        Long drinkId
) {}