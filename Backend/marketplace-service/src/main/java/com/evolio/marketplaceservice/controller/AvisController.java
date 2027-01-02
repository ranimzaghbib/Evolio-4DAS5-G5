package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.AvisDTO;
import com.evolio.marketplaceservice.security.CurrentUserService;
import com.evolio.marketplaceservice.service.AvisService;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur REST pour gérer les avis sur les produits
 * Fournit les endpoints pour créer, modifier, consulter et supprimer des avis
 * 
 * SÉCURITÉ:
 * - Les endpoints de consultation (GET) sont publics
 * - Les endpoints de modification requièrent authentification
 * - Vérification que l'utilisateur ne peut modifier/supprimer que ses propres avis
 */
@RestController
@RequestMapping("/api/avis")
@RequiredArgsConstructor
@Tag(name = "Avis", description = "API de gestion des avis sur les produits")
public class AvisController {
    
    private final AvisService avisService;
    private final CurrentUserService currentUserService;
    
    /**
     * Créer un nouvel avis
     * Vérifie que l'acheteur a acheté le produit et n'a pas déjà laissé d'avis
     * Requiert: authentification (STUDENT ou TEACHER peuvent laisser des avis)
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Créer un avis", 
               description = "Créer un nouvel avis sur un produit (STUDENT ou TEACHER, nécessite un achat préalable)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<AvisDTO> creerAvis(@Valid @RequestBody AvisDTO avisDTO) {
        // Récupérer le Keycloak ID de l'utilisateur du JWT
        String keycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'acheteurKeycloakId du DTO correspond à l'utilisateur connecté
        if (avisDTO.getAcheteurKeycloakId() == null) {
            avisDTO.setAcheteurKeycloakId(keycloakId);
        } else if (!avisDTO.getAcheteurKeycloakId().equals(keycloakId)) {
            // Utilisateur essaie de créer un avis pour quelqu'un d'autre
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        AvisDTO created = avisService.creerAvis(avisDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Modifier un avis existant
     * Seul l'auteur de l'avis peut le modifier
     * Requiert: être le propriétaire de l'avis (STUDENT ou TEACHER)
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Modifier un avis", 
               description = "Modifier un avis existant (uniquement par l'auteur STUDENT ou TEACHER)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<AvisDTO> modifierAvis(
            @Parameter(description = "ID de l'avis") @PathVariable Long id,
            @Valid @RequestBody AvisDTO avisDTO) {
        String acheteurKeycloakId = currentUserService.getCurrentUserId();
        
        AvisDTO updated = avisService.modifierAvis(id, avisDTO, acheteurKeycloakId);
        return ResponseEntity.ok(updated);
    }
    
    /**
     * Supprimer un avis
     * Seul l'auteur de l'avis peut le supprimer
     * Requiert: être le propriétaire de l'avis (STUDENT ou TEACHER)
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Supprimer un avis", 
               description = "Supprimer un avis existant (uniquement par l'auteur STUDENT ou TEACHER)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<Map<String, String>> supprimerAvis(
            @Parameter(description = "ID de l'avis") @PathVariable Long id) {
        String acheteurKeycloakId = currentUserService.getCurrentUserId();
        
        avisService.supprimerAvis(id, acheteurKeycloakId);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Avis supprimé avec succès");
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Récupérer un avis par ID
     * Public (aucune authentification requise)
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un avis", 
               description = "Récupérer un avis par son ID (public)")
    public ResponseEntity<AvisDTO> getAvisById(
            @Parameter(description = "ID de l'avis") @PathVariable Long id) {
        AvisDTO avis = avisService.getAvisById(id);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Récupérer tous les avis d'un produit
     * Public (aucune authentification requise)
     */
    @GetMapping("/produit/{produitId}")
    @Operation(summary = "Avis d'un produit", 
               description = "Obtenir tous les avis d'un produit (public)")
    public ResponseEntity<List<AvisDTO>> getAvisByProduit(
            @Parameter(description = "ID du produit") @PathVariable Long produitId) {
        List<AvisDTO> avis = avisService.getAvisByProduit(produitId);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Récupérer tous les avis laissés par un acheteur
     * Requiert: authentification (STUDENT ou TEACHER voir ses propres avis)
     */
    @GetMapping("/acheteur/{acheteurKeycloakId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Avis d'un acheteur", 
               description = "Obtenir tous les avis laissés par un acheteur (STUDENT ou TEACHER, propriétaire ou admin)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<List<AvisDTO>> getAvisByAcheteur(
            @Parameter(description = "Keycloak ID de l'acheteur") @PathVariable String acheteurKeycloakId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres données
        if (!currentUserKeycloakId.equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        List<AvisDTO> avis = avisService.getAvisByAcheteur(acheteurKeycloakId);
        return ResponseEntity.ok(avis);
    }
    
    /**
     * Vérifier si un acheteur peut laisser un avis sur un produit
     * Requiert: authentification (STUDENT ou TEACHER)
     */
    @GetMapping("/peut-laisser-avis")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Vérifier autorisation d'avis", 
               description = "Vérifier si un acheteur peut laisser un avis sur un produit (STUDENT ou TEACHER)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<Map<String, Boolean>> peutLaisserAvis(
            @Parameter(description = "ID du produit") @RequestParam Long produitId) {
        String acheteurKeycloakId = currentUserService.getCurrentUserId();
        
        boolean peutLaisser = avisService.peutLaisserAvis(acheteurKeycloakId, produitId);
        
        Map<String, Boolean> response = new HashMap<>();
        response.put("peutLaisserAvis", peutLaisser);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Obtenir la note moyenne d'un produit
     * Public (aucune authentification requise)
     */
    @GetMapping("/note-moyenne/{produitId}")
    @Operation(summary = "Note moyenne d'un produit", 
               description = "Calculer la note moyenne d'un produit à partir de tous ses avis (public)")
    public ResponseEntity<Map<String, Object>> getNoteMoyenne(
            @Parameter(description = "ID du produit") @PathVariable Long produitId) {
        Double noteMoyenne = avisService.getNoteMoyenne(produitId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("produitId", produitId);
        response.put("noteMoyenne", noteMoyenne);
        
        return ResponseEntity.ok(response);
    }
}
