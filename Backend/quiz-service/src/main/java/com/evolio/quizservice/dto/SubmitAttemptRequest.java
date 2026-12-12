package com.evolio.quizservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// userId sera extrait du token Keycloak une fois la sécurité en place
public record SubmitAttemptRequest(@NotNull Long userId, @NotNull @Valid List<AnswerRequest> answers) {
}
