package com.evolio.quizservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// userId = UUID de l'étudiant dans UserService (plus tard : extrait du token Keycloak)
public record SubmitAttemptRequest(@NotBlank String userId, @NotNull @Valid List<AnswerRequest> answers) {
}
