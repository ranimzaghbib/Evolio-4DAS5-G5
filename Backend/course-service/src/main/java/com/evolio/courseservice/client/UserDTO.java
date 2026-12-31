package com.evolio.courseservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Copie locale des seuls champs utiles de l'utilisateur (pas de dépendance au code de UserService)
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDTO(String id, String nom, String prenom, String statut) {
}
