package com.evolio.marketplaceservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entité représentant une commande d'achat d'un produit
 * Un apprenant crée une commande pour acheter un produit publié
 * La commande passe par différents statuts : EN_ATTENTE -> PAYEE/ECHOUEE
 */
@Entity
@Table(name = "commandes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Commande {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // UUID Keycloak de l'apprenant qui achète (référence vers UserService)
    @Column(name = "acheteur_keycloak_id", nullable = false, length = 36)
    private String acheteurKeycloakId;
    
    // ID du produit acheté
    @Column(name = "produit_id", nullable = false)
    private Long produitId;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;
    
    // Statut de la commande (EN_ATTENTE, PAYEE, ECHOUEE, ANNULEE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StatutCommande statut;
    
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
    
    // Date du paiement (null si pas encore payée)
    @Column(name = "date_paiement")
    private LocalDateTime datePaiement;
    
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        // Par défaut, une nouvelle commande est EN_ATTENTE
        if (statut == null) {
            statut = StatutCommande.EN_ATTENTE;
        }
    }
}
