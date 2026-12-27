package tn.esprit.userservice.Entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lien "mot de passe oublié" envoyé par email.
 * Seule l'empreinte SHA-256 du jeton est gardée : la base ne permet pas de recréer le lien.
 */
@Entity
@Table(name = "password_reset_tokens", indexes = @Index(name = "idx_reset_email", columnList = "email"))
@Getter
@Setter
@NoArgsConstructor
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 254)
    private String email;

    /** Identifiant de l'utilisateur dans Keycloak */
    @Column(nullable = false, length = 64)
    private String keycloakUserId;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;
}
