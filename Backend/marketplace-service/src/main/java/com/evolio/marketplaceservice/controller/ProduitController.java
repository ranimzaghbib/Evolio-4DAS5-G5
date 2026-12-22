package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.ProduitDTO;
import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.entity.TypeProduit;
import com.evolio.marketplaceservice.service.ProduitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur REST pour gérer les produits du marketplace
 * Fournit les endpoints pour le CRUD et le workflow des statuts
 */
@RestController
@RequestMapping("/api/produits")
@RequiredArgsConstructor
@Tag(name = "Produits", description = "API de gestion des produits pédagogiques")
@CrossOrigin(origins = "*")
public class ProduitController {
    
    private final ProduitService produitService;
    
    /**
     * Créer un nouveau produit (statut BROUILLON)
     */
    @PostMapping
    @Operation(summary = "Créer un produit", description = "Créer un nouveau produit en statut BROUILLON")
    public ResponseEntity<ProduitDTO> creerProduit(@Valid @RequestBody ProduitDTO produitDTO) {
        ProduitDTO created = produitService.creerProduit(produitDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Modifier un produit (uniquement BROUILLON)
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un produit", description = "Modifier un produit (uniquement si statut BROUILLON)")
    public ResponseEntity<ProduitDTO> modifierProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id,
            @Valid @RequestBody ProduitDTO produitDTO,
            @Parameter(description = "ID du vendeur") @RequestParam Long vendeurId) {
        ProduitDTO updated = produitService.modifierProduit(id, produitDTO, vendeurId);
        return ResponseEntity.ok(updated);
    }
    
    /**
     * Soumettre un produit pour validation (BROUILLON -> EN_ATTENTE)
     */
    @PatchMapping("/{id}/soumettre")
    @Operation(summary = "Soumettre pour validation", description = "Soumettre un produit en BROUILLON pour validation par l'admin")
    public ResponseEntity<ProduitDTO> soumettreValidation(
            @Parameter(description = "ID du produit") @PathVariable Long id,
            @Parameter(description = "ID du vendeur") @RequestParam Long vendeurId) {
        ProduitDTO submitted = produitService.soumettrePourValidation(id, vendeurId);
        return ResponseEntity.ok(submitted);
    }
    
    /**
     * Valider un produit (EN_ATTENTE -> PUBLIE) - Admin uniquement
     */
    @PatchMapping("/{id}/valider")
    @Operation(summary = "Valider un produit", description = "Valider un produit EN_ATTENTE (admin uniquement)")
    public ResponseEntity<ProduitDTO> validerProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        ProduitDTO validated = produitService.validerProduit(id);
        return ResponseEntity.ok(validated);
    }
    
    /**
     * Refuser un produit (EN_ATTENTE -> REFUSE) - Admin uniquement
     */
    @PatchMapping("/{id}/refuser")
    @Operation(summary = "Refuser un produit", description = "Refuser un produit EN_ATTENTE (admin uniquement)")
    public ResponseEntity<ProduitDTO> refuserProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        ProduitDTO refused = produitService.refuserProduit(id);
        return ResponseEntity.ok(refused);
    }
    
    /**
     * Archiver un produit (PUBLIE -> ARCHIVE)
     */
    @PatchMapping("/{id}/archiver")
    @Operation(summary = "Archiver un produit", description = "Archiver un produit PUBLIE")
    public ResponseEntity<ProduitDTO> archiverProduit(
            @Parameter(description = "ID du produit") @PathVariable Long id,
            @Parameter(description = "ID du vendeur") @RequestParam Long vendeurId) {
        ProduitDTO archived = produitService.archiverProduit(id, vendeurId);
        return ResponseEntity.ok(archived);
    }
    
    /**
     * Récupérer un produit par ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un produit", description = "Récupérer un produit par son ID")
    public ResponseEntity<ProduitDTO> getProduitById(
            @Parameter(description = "ID du produit") @PathVariable Long id) {
        ProduitDTO produit = produitService.getProduitById(id);
        return ResponseEntity.ok(produit);
    }
    
    /**
     * Récupérer le catalogue (tous les produits PUBLIE)
     */
    @GetMapping("/catalogue")
    @Operation(summary = "Catalogue des produits", description = "Obtenir tous les produits publiés")
    public ResponseEntity<List<ProduitDTO>> getCatalogue() {
        List<ProduitDTO> catalogue = produitService.getCatalogue();
        return ResponseEntity.ok(catalogue);
    }
    
    /**
     * Récupérer les produits d'un vendeur
     */
    @GetMapping("/vendeur/{vendeurId}")
    @Operation(summary = "Produits d'un vendeur", description = "Obtenir tous les produits d'un vendeur")
    public ResponseEntity<List<ProduitDTO>> getProduitsByVendeur(
            @Parameter(description = "ID du vendeur") @PathVariable Long vendeurId) {
        List<ProduitDTO> produits = produitService.getProduitsByVendeur(vendeurId);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Récupérer les produits par statut
     */
    @GetMapping("/statut/{statut}")
    @Operation(summary = "Produits par statut", description = "Obtenir les produits ayant un statut spécifique")
    public ResponseEntity<List<ProduitDTO>> getProduitsByStatut(
            @Parameter(description = "Statut du produit") @PathVariable StatutProduit statut) {
        List<ProduitDTO> produits = produitService.getProduitsByStatut(statut);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Récupérer les produits par type
     */
    @GetMapping("/type/{type}")
    @Operation(summary = "Produits par type", description = "Obtenir les produits publiés d'un type spécifique")
    public ResponseEntity<List<ProduitDTO>> getProduitsByType(
            @Parameter(description = "Type du produit") @PathVariable TypeProduit type) {
        List<ProduitDTO> produits = produitService.getProduitsByType(type);
        return ResponseEntity.ok(produits);
    }
    
    /**
     * Rechercher des produits par mot-clé
     */
    @GetMapping("/recherche")
    @Operation(summary = "Rechercher des produits", description = "Rechercher des produits par mot-clé dans le titre")
    public ResponseEntity<List<ProduitDTO>> rechercherProduits(
            @Parameter(description = "Mot-clé de recherche") @RequestParam String motCle) {
        List<ProduitDTO> produits = produitService.rechercherProduits(motCle);
        return ResponseEntity.ok(produits);
    }
}
