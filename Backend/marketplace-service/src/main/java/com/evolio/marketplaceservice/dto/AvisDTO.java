package com.evolio.marketplaceservice.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO pour transférer les données d'un avis
 * Utilisé pour les requêtes et réponses de l'API
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvisDTO {
    
    private Long id;
    
    @NotNull(message = "L'ID du produit est obligatoire")
    private Long produitId;
    
    @NotNull(message = "L'ID de l'acheteur est obligatoire")
    private String acheteurKeycloakId;
    
    @NotNull(message = "La note est obligatoire")
    @Min(value = 1, message = "La note minimum est 1")
    @Max(value = 5, message = "La note maximum est 5")
    private Integer note;
    
    @Size(max = 1000, message = "Le commentaire ne peut pas dépasser 1000 caractères")
    private String commentaire;
    
    private LocalDateTime dateCreation;
    
    // Informations supplémentaires (non stockées en base)
    private String titreProduit;
}
