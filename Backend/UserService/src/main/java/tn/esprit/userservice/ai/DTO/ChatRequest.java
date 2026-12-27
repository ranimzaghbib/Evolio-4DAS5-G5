package tn.esprit.userservice.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ChatRequest(

        @NotBlank(message = "La question ne doit pas être vide")
        @Size(max = 2000, message = "La question ne doit pas dépasser 2000 caractères")
        String question,

        // Messages précédents de la conversation (facultatif), du plus ancien au plus récent
        @Size(max = 40, message = "La conversation est trop longue : commencez-en une nouvelle")
        List<OllamaMessage> history

) {
}
