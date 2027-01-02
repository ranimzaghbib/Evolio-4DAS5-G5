package com.evolio.marketplaceservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entité représentant un produit pédagogique dans le marketplace
 * Les enseignants créent des produits (séries, résumés, corrigés, livres)
 * qui peuvent être achetés par les apprenants
 */
@Entity
@Table(name = "produits")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Produit {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // UUID Keycloak de l'enseignant qui vend ce produit (référence vers UserService)
    @Column(name = "vendeur_keycloak_id", nullable = false, length = 36)
    private String vendeurKeycloakId;
    
    @Column(nullable = false, length = 200)
    private String titre;
    
    @Column(length = 2000)
    private String description;
    
    // Type de produit (SERIE, RESUME, CORRIGE, LIVRE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private TypeProduit type;
    
    @Column(length = 100)
    private String matiere;
    
    @Column(length = 100)
    private String niveau;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;
    
    // URL du fichier téléchargeable (PDF, etc.)
    @Column(name = "fichier_url", length = 500)
    private String fichierUrl;
    
    // Statut du produit (BROUILLON, EN_ATTENTE, PUBLIE, REFUSE, ARCHIVE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StatutProduit statut;
    
    // Référence optionnelle vers un cours (si le produit est lié à un cours spécifique)
    @Column(name = "cours_id")
    private Long coursId;
    
    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;
    
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        // Par défaut, un nouveau produit est en BROUILLON
        if (statut == null) {
            statut = StatutProduit.BROUILLON;
        }
    }
}
