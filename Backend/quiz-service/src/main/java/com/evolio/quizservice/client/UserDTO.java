package com.evolio.quizservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Copie locale des seuls champs utiles d'un utilisateur (pas de dépendance au code de UserService)
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDTO(String id, String nom, String prenom, String email, String statut) {
}
