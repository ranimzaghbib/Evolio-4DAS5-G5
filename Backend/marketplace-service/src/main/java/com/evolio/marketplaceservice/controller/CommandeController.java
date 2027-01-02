package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.CommandeDTO;
import com.evolio.marketplaceservice.security.CurrentUserService;
import com.evolio.marketplaceservice.service.CommandeService;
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
 * Contrôleur REST pour gérer les commandes
 * Fournit les endpoints pour créer des commandes, payer et télécharger des produits
 * 
 * SÉCURITÉ:
 * - Tous les endpoints requièrent une authentification OAuth2
 * - Vérification que l'utilisateur ne peut accéder qu'à ses propres commandes
 */
@RestController
@RequestMapping("/api/commandes")
@RequiredArgsConstructor
@Tag(name = "Commandes", description = "API de gestion des commandes et achats")
public class CommandeController {
    
    private final CommandeService commandeService;
    private final CurrentUserService currentUserService;
    
    /**
     * Créer une nouvelle commande (statut EN_ATTENTE)
     * Requiert: authentification (STUDENT ou TEACHER achètent)
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Créer une commande", 
               description = "Créer une nouvelle commande pour acheter un produit (STUDENT ou TEACHER, statut EN_ATTENTE)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<CommandeDTO> creerCommande(@Valid @RequestBody CommandeDTO commandeDTO) {
        // Récupérer le Keycloak ID de l'utilisateur du JWT
        String keycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'acheteurKeycloakId du DTO correspond à l'utilisateur connecté
        if (commandeDTO.getAcheteurKeycloakId() == null) {
            commandeDTO.setAcheteurKeycloakId(keycloakId);
        } else if (!commandeDTO.getAcheteurKeycloakId().equals(keycloakId)) {
            // Utilisateur essaie de créer une commande pour quelqu'un d'autre
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        CommandeDTO created = commandeService.creerCommande(commandeDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Payer une commande (simulation)
     * EN_ATTENTE -> PAYEE ou ECHOUEE
     * Requiert: authentification (STUDENT ou TEACHER)
     * 
     * SÉCURITÉ: Vérifie que l'utilisateur connecté est le propriétaire de la commande
     */
    @PostMapping("/{id}/payer")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Payer une commande", 
               description = "Simuler le paiement d'une commande (STUDENT ou TEACHER). Paramètre 'simulerEchec' pour tester un échec",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<CommandeDTO> payerCommande(
            @Parameter(description = "ID de la commande") @PathVariable Long id,
            @Parameter(description = "Simuler un échec de paiement (true/false)") 
            @RequestParam(defaultValue = "false") boolean simulerEchec) {
        
        // Récupérer le Keycloak ID de l'utilisateur connecté
        String acheteurKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur est propriétaire ou ADMIN
        CommandeDTO commande = commandeService.getCommandeById(id);
        if (!commande.getAcheteurKeycloakId().equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        CommandeDTO payed = commandeService.payerCommande(id, simulerEchec);
        return ResponseEntity.ok(payed);
    }
    
    /**
     * Annuler une commande (EN_ATTENTE -> ANNULEE)
     * Requiert: être le propriétaire de la commande (STUDENT ou TEACHER)
     */
    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Annuler une commande", 
               description = "Annuler une commande EN_ATTENTE (STUDENT ou TEACHER propriétaire uniquement)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<CommandeDTO> annulerCommande(
            @Parameter(description = "ID de la commande") @PathVariable Long id) {
        String acheteurKeycloakId = currentUserService.getCurrentUserId();
        
        CommandeDTO cancelled = commandeService.annulerCommande(id, acheteurKeycloakId);
        return ResponseEntity.ok(cancelled);
    }
    
    /**
     * Récupérer une commande par ID
     * Requiert: authentification (STUDENT ou TEACHER voir sa commande)
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Obtenir une commande", 
               description = "Récupérer une commande par son ID (STUDENT ou TEACHER propriétaire ou admin)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<CommandeDTO> getCommandeById(
            @Parameter(description = "ID de la commande") @PathVariable Long id) {
        CommandeDTO commande = commandeService.getCommandeById(id);
        
        // Vérifier que l'utilisateur accède à ses propres données
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        if (!currentUserKeycloakId.equals(commande.getAcheteurKeycloakId()) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        return ResponseEntity.ok(commande);
    }
    
    /**
     * Récupérer toutes les commandes d'un acheteur
     * Requiert: être l'acheteur ou ADMIN (STUDENT ou TEACHER)
     */
    @GetMapping("/acheteur/{acheteurKeycloakId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Commandes d'un acheteur", 
               description = "Obtenir toutes les commandes d'un acheteur (STUDENT ou TEACHER propriétaire ou admin)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<List<CommandeDTO>> getCommandesByAcheteur(
            @Parameter(description = "Keycloak ID de l'acheteur") @PathVariable String acheteurKeycloakId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres données
        if (!currentUserKeycloakId.equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        List<CommandeDTO> commandes = commandeService.getCommandesByAcheteur(acheteurKeycloakId);
        return ResponseEntity.ok(commandes);
    }
    
    /**
     * Récupérer la bibliothèque d'un acheteur (commandes PAYEE)
     * Requiert: être l'acheteur ou ADMIN (STUDENT ou TEACHER)
     */
    @GetMapping("/bibliotheque/{acheteurKeycloakId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Bibliothèque de l'acheteur", 
               description = "Obtenir tous les produits achetés par un acheteur (STUDENT ou TEACHER, commandes PAYEE, propriétaire ou admin)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<List<CommandeDTO>> getBibliotheque(
            @Parameter(description = "Keycloak ID de l'acheteur") @PathVariable String acheteurKeycloakId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres données
        if (!currentUserKeycloakId.equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        List<CommandeDTO> bibliotheque = commandeService.getBibliotheque(acheteurKeycloakId);
        return ResponseEntity.ok(bibliotheque);
    }
    
    /**
     * Télécharger un produit acheté
     * Vérifie que l'acheteur a une commande PAYEE pour ce produit
     * Requiert: authentification (STUDENT ou TEACHER)
     */
    @GetMapping("/telecharger")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Télécharger un produit", 
               description = "Télécharger un produit acheté (STUDENT ou TEACHER, nécessite une commande PAYEE)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<Map<String, String>> telechargerProduit(
            @Parameter(description = "ID du produit") @RequestParam Long produitId,
            @Parameter(description = "Keycloak ID de l'acheteur") @RequestParam String acheteurKeycloakId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres données
        if (!currentUserKeycloakId.equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        String fichierUrl = commandeService.telechargerProduit(produitId, acheteurKeycloakId);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Téléchargement autorisé");
        response.put("fichierUrl", fichierUrl);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Vérifier si un acheteur peut télécharger un produit
     * Requiert: authentification (STUDENT ou TEACHER)
     */
    @GetMapping("/peut-telecharger")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    @Operation(summary = "Vérifier autorisation de téléchargement", 
               description = "Vérifier si un acheteur peut télécharger un produit (STUDENT ou TEACHER)",
               security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<Map<String, Boolean>> peutTelecharger(
            @Parameter(description = "Keycloak ID de l'acheteur") @RequestParam String acheteurKeycloakId,
            @Parameter(description = "ID du produit") @RequestParam Long produitId) {
        String currentUserKeycloakId = currentUserService.getCurrentUserId();
        
        // Vérifier que l'utilisateur accède à ses propres données
        if (!currentUserKeycloakId.equals(acheteurKeycloakId) && !currentUserService.hasRole("ADMIN")) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        
        boolean peutTelecharger = commandeService.peutTelecharger(acheteurKeycloakId, produitId);
        
        Map<String, Boolean> response = new HashMap<>();
        response.put("peutTelecharger", peutTelecharger);
        
        return ResponseEntity.ok(response);
    }
}
