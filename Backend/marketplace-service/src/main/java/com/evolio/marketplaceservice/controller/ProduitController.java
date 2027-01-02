package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.ProduitDTO;
import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.entity.TypeProduit;
import com.evolio.marketplaceservice.security.CurrentUserService;
import com.evolio.marketplaceservice.service.ProduitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur REST pour gérer les produits du marketplace
 * Fournit les endpoints pour le CRUD et le workflow des statuts
 * 
 * SÉCURITÉ:
 * - Les endpoints publics (catalogue, recherche, type) ne requièrent pas d'authentification
 * - Les endpoints d'écriture requièrent une authentification OAuth2 valide
 * - Les endpoints admin requièrent le rôle ADMIN
 * - Vérification que l'utilisateur est bien propriétaire de ses données
 */
@RestController
@RequestMapping("/api/produits")
@RequiredArgsConstructor
@Tag(name = "Produits", description = "API de gestion des produits pédagogiques")
public class ProduitController {
    
    private final ProduitService produitService;
    private final CurrentUserService currentUserService;
    
    /**
     * Créer un nouveau produit (statut BROUILLON)
     * Requiert: authentification (vendeur crée ses propres produits)
     */
    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Créer un produit", description = "Créer un nouveau produit en statut BROUILLON (TEACHER uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> creerProduit(@Valid @RequestBody ProduitDTO produitDTO) {
        // Récupérer le Keycloak ID de l'utilisateur du JWT
        String keycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que le vendeurKeycloakId du DTO correspond à l'utilisateur connecté
        if (produitDTO.getVendeurKeycloakId() == null) {
            produitDTO.setVendeurKeycloakId(keycloakId);
        } else if (!produitDTO.getVendeurKeycloakId().equals(keycloakId)) {
            // Utilisateur essaie de créer un produit pour quelqu'un d'autre
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        ProduitDTO created = produitService.creerProduit(produitDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Modifier un produit (uniquement BROUILLON)
     * Requiert: être le propriétaire du produit
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Modifier un produit", description = "Modifier un produit (TEACHER propriétaire uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> modifierProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id,
            @Valid @RequestBody ProduitDTO produitDTO) {
        String vendeurKeycloakId = currentUserService.getCurrentUserId();
        
        ProduitDTO updated = produitService.modifierProduit(id, produitDTO, vendeurKeycloakId);
        return ResponseEntity.ok(updated);
    }
    
    /**
     * Soumettre un produit pour validation (BROUILLON -> EN_ATTENTE)
     * Requiert: être le propriétaire du produit
     */
    @PatchMapping("/{id}/soumettre")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Soumettre pour validation", description = "Soumettre un produit (TEACHER propriétaire uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> soumettreValidation(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        String vendeurKeycloakId = currentUserService.getCurrentUserId();
        
        ProduitDTO submitted = produitService.soumettrePourValidation(id, vendeurKeycloakId);
        return ResponseEntity.ok(submitted);
    }
    
    /**
     * Valider un produit (EN_ATTENTE -> PUBLIE)
     * Requiert: rôle ADMIN
     */
    @PatchMapping("/{id}/valider")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Valider un produit", description = "Valider un produit EN_ATTENTE (admin uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> validerProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        ProduitDTO validated = produitService.validerProduit(id);
        return ResponseEntity.ok(validated);
    }
    
    /**
     * Refuser un produit (EN_ATTENTE -> REFUSE)
     * Requiert: rôle ADMIN
     */
    @PatchMapping("/{id}/refuser")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Refuser un produit", description = "Refuser un produit EN_ATTENTE (admin uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> refuserProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        ProduitDTO refused = produitService.refuserProduit(id);
        return ResponseEntity.ok(refused);
    }
    
    /**
     * Archiver un produit (PUBLIE -> ARCHIVE)
     * Requiert: être le propriétaire du produit
     */
    @PatchMapping("/{id}/archiver")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Archiver un produit", description = "Archiver un produit (TEACHER propriétaire uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ProduitDTO> archiverProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        String vendeurKeycloakId = currentUserService.getCurrentUserId();
        
        ProduitDTO archived = produitService.archiverProduit(id, vendeurKeycloakId);
        return ResponseEntity.ok(archived);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un produit", description = "Récupérer un produit par son ID (public pour les produits PUBLIE, privé sinon)")
    public ResponseEntity<ProduitDTO> getProduitById(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        // Récupérer l'utilisateur actuel (peut être null si non-authentifié)
        String currentUserKeycloakId = null;
        boolean isAdmin = false;
        
        try {
            currentUserKeycloakId = currentUserService.getCurrentUserId();
            isAdmin = currentUserService.hasRole("ADMIN");
        } catch (IllegalStateException e) {
            // Utilisateur non-authentifié, currentUserKeycloakId restera null
        }
        
        ProduitDTO produit = produitService.getProduitById(id, currentUserKeycloakId, isAdmin);
        return ResponseEntity.ok(produit);
    }
    
    /**
     * Récupérer le catalogue (tous les produits PUBLIE)
     * Public (aucune authentification requise)
     */
    @GetMapping("/catalogue")
    @Operation(summary = "Catalogue des produits", description = "Obtenir tous les produits publiés (public)")
    public ResponseEntity<List<ProduitDTO>> getCatalogue() {
        List<ProduitDTO> catalogue = produitService.getCatalogue();
        return ResponseEntity.ok(catalogue);
    }
    
    /**
     * Récupérer les produits d'un vendeur
     * 
     * SÉCURITÉ:
     * - TEACHER: Peut voir ses propres produits (tous les statuts)
     * - ADMIN: Peut voir tous les produits de tous les vendeurs
     * - STUDENT: Accès refusé (les étudiants ne peuvent pas gérer des produits)
     * 
     * Requiert: authentification + rôle TEACHER ou ADMIN
     */
    @GetMapping("/vendeur/{vendeurKeycloakId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Produits d'un vendeur", description = "Obtenir tous les produits d'un vendeur (TEACHER propriétaire ou ADMIN)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<List<ProduitDTO>> getProduitsByVendeur(
            @Parameter(description = "Keycloak ID du vendeur") @PathVariable String vendeurKeycloakId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres produits ou est ADMIN
        if (!currentUserKeycloakId.equals(vendeurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        List<ProduitDTO> produits = produitService.getProduitsByVendeur(vendeurKeycloakId);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Récupérer les produits par statut
     * Requiert: rôle ADMIN (voir tous les statuts)
     */
    @GetMapping("/statut/{statut}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Produits par statut", description = "Obtenir les produits ayant un statut spécifique (admin uniquement)",
        security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<List<ProduitDTO>> getProduitsByStatut(
            @Parameter(description = "Statut du produit") @PathVariable StatutProduit statut) {
        List<ProduitDTO> produits = produitService.getProduitsByStatut(statut);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Récupérer les produits par type
     * Public - retourne uniquement les produits PUBLIE
     */
    @GetMapping("/type/{type}")
    @Operation(summary = "Produits par type", description = "Obtenir les produits publiés d'un type spécifique (public)")
    public ResponseEntity<List<ProduitDTO>> getProduitsByType(
            @Parameter(description = "Type du produit") @PathVariable TypeProduit type) {
        List<ProduitDTO> produits = produitService.getProduitsByType(type);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Rechercher des produits par mot-clé
     * Public - retourne uniquement les produits PUBLIE
     */
    @GetMapping("/recherche")
    @Operation(summary = "Rechercher des produits", description = "Rechercher des produits publiés par mot-clé dans le titre (public)")
    public ResponseEntity<List<ProduitDTO>> rechercherProduits(
            @Parameter(description = "Mot-clé de recherche") @RequestParam String motCle) {
        List<ProduitDTO> produits = produitService.rechercherProduits(motCle);
        return ResponseEntity.ok(produits);
    }
}
