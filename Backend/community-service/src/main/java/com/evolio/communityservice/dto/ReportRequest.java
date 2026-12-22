package com.evolio.communityservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotNull(message = "Le post est obligatoire")
        Long postId,
        /** Optionnel : à renseigner seulement pour signaler une réponse. */
        Long replyId,
        @NotBlank(message = "La raison est obligatoire")
        @Size(max = 500, message = "La raison ne doit pas dépasser 500 caractères")
        String reason) {
}
