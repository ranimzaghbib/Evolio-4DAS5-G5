package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.AvisDTO;
import com.evolio.marketplaceservice.service.AvisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur REST pour gérer les avis sur les produits
 * Fournit les endpoints pour créer, modifier, consulter et supprimer des avis
 */
@RestController
@RequestMapping("/api/avis")
@RequiredArgsConstructor
@Tag(name = "Avis", description = "API de gestion des avis sur les produits")
@CrossOrigin(origins = "*")
public class AvisController {
    
    private final AvisService avisService;
    
    /**
     * Créer un nouvel avis
     * Vérifie que l'acheteur a acheté le produit et n'a pas déjà laissé d'avis
     */
    @PostMapping
    @Operation(summary = "Créer un avis", 
               description = "Créer un nouvel avis sur un produit (nécessite un achat préalable)")
    public ResponseEntity<AvisDTO> creerAvis(@Valid @RequestBody AvisDTO avisDTO) {
        AvisDTO created = avisService.creerAvis(avisDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Modifier un avis existant
     * Seul l'auteur de l'avis peut le modifier
     */
    @PutMapping("/{id}")
    @Operation(summary = "Modifier un avis", 
               description = "Modifier un avis existant (uniquement par l'auteur)")
    public ResponseEntity<AvisDTO> modifierAvis(
            @Parameter(description = "ID de l'avis") @PathVariable Long id,
            @Valid @RequestBody AvisDTO avisDTO,
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId) {
        AvisDTO updated = avisService.modifierAvis(id, avisDTO, acheteurId);
        return ResponseEntity.ok(updated);
    }
    
    /**
     * Supprimer un avis
     * Seul l'auteur de l'avis peut le supprimer
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un avis", 
               description = "Supprimer un avis existant (uniquement par l'auteur)")
    public ResponseEntity<Map<String, String>> supprimerAvis(
            @Parameter(description = "ID de l'avis") @PathVariable Long id,
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId) {
        avisService.supprimerAvis(id, acheteurId);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Avis supprimé avec succès");
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Récupérer un avis par ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un avis", 
               description = "Récupérer un avis par son ID")
    public ResponseEntity<AvisDTO> getAvisById(
            @Parameter(description = "ID de l'avis") @PathVariable Long id) {
        AvisDTO avis = avisService.getAvisById(id);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Récupérer tous les avis d'un produit
     */
    @GetMapping("/produit/{produitId}")
    @Operation(summary = "Avis d'un produit", 
               description = "Obtenir tous les avis d'un produit")
    public ResponseEntity<List<AvisDTO>> getAvisByProduit(
            @Parameter(description = "ID du produit") @PathVariable Long produitId) {
        List<AvisDTO> avis = avisService.getAvisByProduit(produitId);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Récupérer tous les avis laissés par un acheteur
     */
    @GetMapping("/acheteur/{acheteurId}")
    @Operation(summary = "Avis d'un acheteur", 
               description = "Obtenir tous les avis laissés par un acheteur")
    public ResponseEntity<List<AvisDTO>> getAvisByAcheteur(
            @Parameter(description = "ID de l'acheteur") @PathVariable Long acheteurId) {
        List<AvisDTO> avis = avisService.getAvisByAcheteur(acheteurId);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Vérifier si un acheteur peut laisser un avis sur un produit
     */
    @GetMapping("/peut-laisser-avis")
    @Operation(summary = "Vérifier autorisation d'avis", 
               description = "Vérifier si un acheteur peut laisser un avis sur un produit")
    public ResponseEntity<Map<String, Boolean>> peutLaisserAvis(
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId,
            @Parameter(description = "ID du produit") @RequestParam Long produitId) {
        boolean peutLaisser = avisService.peutLaisserAvis(acheteurId, produitId);
        
        Map<String, Boolean> response = new HashMap<>();
        response.put("peutLaisserAvis", peutLaisser);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Obtenir la note moyenne d'un produit
     */
    @GetMapping("/note-moyenne/{produitId}")
    @Operation(summary = "Note moyenne d'un produit", 
               description = "Calculer la note moyenne d'un produit à partir de tous ses avis")
    public ResponseEntity<Map<String, Object>> getNoteMoyenne(
            @Parameter(description = "ID du produit") @PathVariable Long produitId) {
        Double noteMoyenne = avisService.getNoteMoyenne(produitId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("produitId", produitId);
        response.put("noteMoyenne", noteMoyenne);
        
        return ResponseEntity.ok(response);
    }
}
