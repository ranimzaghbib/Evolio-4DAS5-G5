package tn.esprit.userservice.Service;

/** Publié quand un compte vient d'être créé depuis le site (après succès dans Keycloak). */
public record AccountCreatedEvent(String email, String firstName) {
}
