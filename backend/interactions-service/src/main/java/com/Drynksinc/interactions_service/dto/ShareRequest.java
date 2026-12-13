package com.Drynksinc.interactions_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ShareRequest(
        @NotNull(message = "O toUserId é obrigatório")
        Long toUserId,

        @NotNull(message = "O drinkId é obrigatório")
        Long drinkId,

        @Size(max = 300, message = "A mensagem não pode ter mais de 300 caracteres")
        String message
) {}