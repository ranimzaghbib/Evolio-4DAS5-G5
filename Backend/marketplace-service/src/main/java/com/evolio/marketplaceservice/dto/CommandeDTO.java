package com.evolio.marketplaceservice.dto;

import com.evolio.marketplaceservice.entity.StatutCommande;
import com.evolio.marketplaceservice.entity.TypeProduit;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO pour transférer les données d'une commande
 * Utilisé pour les requêtes et réponses de l'API
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommandeDTO {
    
    private Long id;
    
    @NotNull(message = "L'ID de l'acheteur est obligatoire")
    private String acheteurKeycloakId;
    
    @NotNull(message = "L'ID du produit est obligatoire")
    private Long produitId;
    
    private BigDecimal montant;
    
    private StatutCommande statut;
    
    private LocalDateTime dateCreation;
    
    private LocalDateTime datePaiement;
    
    // Informations supplémentaires (non stockées en base)
    private String titreProduit;
    private TypeProduit typeProduit;
    private String vendeurKeycloakId;
}
