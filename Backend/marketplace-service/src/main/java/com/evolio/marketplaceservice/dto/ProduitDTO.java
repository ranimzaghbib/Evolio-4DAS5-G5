package com.evolio.marketplaceservice.dto;

import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.entity.TypeProduit;
import jakarta.validation.constraints.*;
import jakarta.annotation.Nullable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO pour transférer les données d'un produit
 * Utilisé pour les requêtes et réponses de l'API
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProduitDTO {
    
    private Long id;
    
    @Nullable
    private String vendeurKeycloakId;
    
    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 200, message = "Le titre ne peut pas dépasser 200 caractères")
    private String titre;
    
    @Size(max = 2000, message = "La description ne peut pas dépasser 2000 caractères")
    private String description;
    
    @NotNull(message = "Le type de produit est obligatoire")
    private TypeProduit type;
    
    @Size(max = 100, message = "La matière ne peut pas dépasser 100 caractères")
    private String matiere;
    
    @Size(max = 100, message = "Le niveau ne peut pas dépasser 100 caractères")
    private String niveau;
    
    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.0", inclusive = false, message = "Le prix doit être supérieur à 0")
    private BigDecimal prix;
    
    @Size(max = 500, message = "L'URL du fichier ne peut pas dépasser 500 caractères")
    private String fichierUrl;
    
    private StatutProduit statut;
    
    private Long coursId;
    
    private LocalDateTime dateCreation;
    
    // Champs calculés (non stockés en base)
    private Double noteMoyenne;
    private Long nombreAvis;
    private Long nombreVentes;
}
