package com.evolio.communityservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyRequest(
        @NotBlank(message = "Le contenu est obligatoire")
        @Size(max = 1000, message = "Le contenu ne doit pas dépasser 1000 caractères")
        String content) {
}
