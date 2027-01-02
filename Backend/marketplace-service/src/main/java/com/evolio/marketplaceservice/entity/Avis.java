package com.evolio.marketplaceservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entité représentant un avis/évaluation sur un produit
 * Un apprenant peut laisser un avis UNIQUEMENT s'il a acheté le produit (commande PAYEE)
 * Un seul avis par acheteur par produit
 */
@Entity
@Table(name = "avis", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"produit_id", "acheteur_keycloak_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Avis {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // ID du produit évalué
    @Column(name = "produit_id", nullable = false)
    private Long produitId;
    
    // UUID Keycloak de l'apprenant qui laisse l'avis (référence vers UserService)
    @Column(name = "acheteur_keycloak_id", nullable = false, length = 36)
    private String acheteurKeycloakId;
    
    // Note de 1 à 5
    @Column(nullable = false)
    private Integer note;
    
    @Column(length = 1000)
    private String commentaire;
    
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
    
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        // Validation : la note doit être entre 1 et 5
        if (note != null && (note < 1 || note > 5)) {
            throw new IllegalArgumentException("La note doit être entre 1 et 5");
        }
    }
}
