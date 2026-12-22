package com.evolio.marketplaceservice.controller;

import com.evolio.marketplaceservice.dto.CommandeDTO;
import com.evolio.marketplaceservice.service.CommandeService;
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
 * Contrôleur REST pour gérer les commandes
 * Fournit les endpoints pour créer des commandes, payer et télécharger des produits
 */
@RestController
@RequestMapping("/api/commandes")
@RequiredArgsConstructor
@Tag(name = "Commandes", description = "API de gestion des commandes et achats")
@CrossOrigin(origins = "*")
public class CommandeController {
    
    private final CommandeService commandeService;
    
    /**
     * Créer une nouvelle commande (statut EN_ATTENTE)
     */
    @PostMapping
    @Operation(summary = "Créer une commande", 
               description = "Créer une nouvelle commande pour acheter un produit (statut EN_ATTENTE)")
    public ResponseEntity<CommandeDTO> creerCommande(@Valid @RequestBody CommandeDTO commandeDTO) {
        CommandeDTO created = commandeService.creerCommande(commandeDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
    
    /**
     * Payer une commande (simulation)
     * EN_ATTENTE -> PAYEE ou ECHOUEE
     */
    @PostMapping("/{id}/payer")
    @Operation(summary = "Payer une commande", 
               description = "Simuler le paiement d'une commande. Paramètre 'simulerEchec' pour tester un échec")
    public ResponseEntity<CommandeDTO> payerCommande(
            @Parameter(description = "ID de la commande") @PathVariable Long id,
            @Parameter(description = "Simuler un échec de paiement (true/false)") 
            @RequestParam(defaultValue = "false") boolean simulerEchec) {
        CommandeDTO payed = commandeService.payerCommande(id, simulerEchec);
        return ResponseEntity.ok(payed);
    }
    
    /**
     * Annuler une commande (EN_ATTENTE -> ANNULEE)
     */
    @PatchMapping("/{id}/annuler")
    @Operation(summary = "Annuler une commande", 
               description = "Annuler une commande EN_ATTENTE")
    public ResponseEntity<CommandeDTO> annulerCommande(
            @Parameter(description = "ID de la commande") @PathVariable Long id,
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId) {
        CommandeDTO cancelled = commandeService.annulerCommande(id, acheteurId);
        return ResponseEntity.ok(cancelled);
    }
    
    /**
     * Récupérer une commande par ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir une commande", 
               description = "Récupérer une commande par son ID")
    public ResponseEntity<CommandeDTO> getCommandeById(
            @Parameter(description = "ID de la commande") @PathVariable Long id) {
        CommandeDTO commande = commandeService.getCommandeById(id);
        return ResponseEntity.ok(commande);
    }
    
    /**
     * Récupérer toutes les commandes d'un acheteur
     */
    @GetMapping("/acheteur/{acheteurId}")
    @Operation(summary = "Commandes d'un acheteur", 
               description = "Obtenir toutes les commandes d'un acheteur")
    public ResponseEntity<List<CommandeDTO>> getCommandesByAcheteur(
            @Parameter(description = "ID de l'acheteur") @PathVariable Long acheteurId) {
        List<CommandeDTO> commandes = commandeService.getCommandesByAcheteur(acheteurId);
        return ResponseEntity.ok(commandes);
    }
    
    /**
     * Récupérer la bibliothèque d'un acheteur (commandes PAYEE)
     */
    @GetMapping("/bibliotheque/{acheteurId}")
    @Operation(summary = "Bibliothèque de l'acheteur", 
               description = "Obtenir tous les produits achetés par un acheteur (commandes PAYEE)")
    public ResponseEntity<List<CommandeDTO>> getBibliotheque(
            @Parameter(description = "ID de l'acheteur") @PathVariable Long acheteurId) {
        List<CommandeDTO> bibliotheque = commandeService.getBibliotheque(acheteurId);
        return ResponseEntity.ok(bibliotheque);
    }
    
    /**
     * Télécharger un produit acheté
     * Vérifie que l'acheteur a une commande PAYEE pour ce produit
     */
    @GetMapping("/telecharger")
    @Operation(summary = "Télécharger un produit", 
               description = "Télécharger un produit acheté (nécessite une commande PAYEE)")
    public ResponseEntity<Map<String, String>> telechargerProduit(
            @Parameter(description = "ID du produit") @RequestParam Long produitId,
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId) {
        String fichierUrl = commandeService.telechargerProduit(produitId, acheteurId);
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Téléchargement autorisé");
        response.put("fichierUrl", fichierUrl);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Vérifier si un acheteur peut télécharger un produit
     */
    @GetMapping("/peut-telecharger")
    @Operation(summary = "Vérifier autorisation de téléchargement", 
               description = "Vérifier si un acheteur peut télécharger un produit")
    public ResponseEntity<Map<String, Boolean>> peutTelecharger(
            @Parameter(description = "ID de l'acheteur") @RequestParam Long acheteurId,
            @Parameter(description = "ID du produit") @RequestParam Long produitId) {
        boolean peutTelecharger = commandeService.peutTelecharger(acheteurId, produitId);
        
        Map<String, Boolean> response = new HashMap<>();
        response.put("peutTelecharger", peutTelecharger);
        
        return ResponseEntity.ok(response);
    }
}
