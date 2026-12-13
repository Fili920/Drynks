package com.Drynksinc.interactions_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "O texto do comentário é obrigatório")
        @Size(max = 1000, message = "O comentário não pode ter mais de 1000 caracteres")
        String text
) {}