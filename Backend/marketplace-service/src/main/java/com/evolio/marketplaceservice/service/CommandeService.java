package com.evolio.marketplaceservice.service;

import com.evolio.marketplaceservice.dto.CommandeDTO;
import com.evolio.marketplaceservice.entity.Commande;
import com.evolio.marketplaceservice.entity.Produit;
import com.evolio.marketplaceservice.entity.StatutCommande;
import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.exception.BusinessException;
import com.evolio.marketplaceservice.exception.ResourceNotFoundException;
import com.evolio.marketplaceservice.repository.CommandeRepository;
import com.evolio.marketplaceservice.repository.ProduitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service pour gérer la logique métier des commandes
 * Gère la création de commandes, le paiement simulé et les règles métier d'achat
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CommandeService {
    
    private final CommandeRepository commandeRepository;
    private final ProduitRepository produitRepository;
    
    /**
     * Créer une nouvelle commande
     * Règles :
     * - Le produit doit être PUBLIE
     * - L'acheteur ne peut pas acheter son propre produit
     * - L'acheteur ne peut pas acheter deux fois le même produit
     * Note : La vérification du rôle STUDENT/TEACHER doit être faite par @PreAuthorize
     */
    public CommandeDTO creerCommande(CommandeDTO commandeDTO) {
        log.info("Création d'une commande pour l'acheteur Keycloak ID: {} et produit ID: {}", 
                commandeDTO.getAcheteurKeycloakId(), commandeDTO.getProduitId());
        
        // Récupérer le produit
        Produit produit = produitRepository.findById(commandeDTO.getProduitId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", commandeDTO.getProduitId()));
        
        // Vérifier que le produit est PUBLIE
        if (produit.getStatut() != StatutProduit.PUBLIE) {
            throw new BusinessException("Ce produit n'est pas disponible à l'achat");
        }
        
        // Vérifier que l'acheteur n'est pas le vendeur
        if (produit.getVendeurKeycloakId().equals(commandeDTO.getAcheteurKeycloakId())) {
            throw new BusinessException("Vous ne pouvez pas acheter votre propre produit");
        }
        
        // Vérifier que l'acheteur n'a pas déjà acheté ce produit
        boolean dejaAchete = commandeRepository.hasAlreadyPurchased(
                commandeDTO.getAcheteurKeycloakId(), 
                commandeDTO.getProduitId()
        );
        
        if (dejaAchete) {
            throw new BusinessException("Vous avez déjà acheté ce produit");
        }
        
        // Créer la commande avec le statut EN_ATTENTE
        Commande commande = Commande.builder()
                .acheteurKeycloakId(commandeDTO.getAcheteurKeycloakId())
                .produitId(commandeDTO.getProduitId())
                .montant(produit.getPrix())
                .statut(StatutCommande.EN_ATTENTE)
                .build();
        
        Commande savedCommande = commandeRepository.save(commande);
        log.info("Commande créée avec succès, ID: {}", savedCommande.getId());
        
        return convertToDTO(savedCommande, produit);
    }
    
    /**
     * Payer une commande (simulation)
     * Paramètre simulerEchec permet de tester un échec de paiement
     * 
     * Règles :
     * - La commande doit être EN_ATTENTE
     * - Le paiement change le statut en PAYEE ou ECHOUEE
     * - Méthode transactionnelle (@Transactional)
     */
    public CommandeDTO payerCommande(Long commandeId, boolean simulerEchec) {
        log.info("Tentative de paiement pour la commande ID: {}", commandeId);
        
        // Récupérer la commande
        Commande commande = commandeRepository.findById(commandeId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande", "id", commandeId));
        
        // Vérifier que la commande est EN_ATTENTE
        if (commande.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new BusinessException("Seules les commandes EN_ATTENTE peuvent être payées");
        }
        
        // Récupérer le produit pour les informations
        Produit produit = produitRepository.findById(commande.getProduitId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", commande.getProduitId()));
        
        // Simuler le paiement
        if (simulerEchec) {
            // Échec du paiement
            commande.setStatut(StatutCommande.ECHOUEE);
            log.warn("Paiement échoué pour la commande ID: {}", commandeId);
        } else {
            // Paiement réussi
            commande.setStatut(StatutCommande.PAYEE);
            commande.setDatePaiement(LocalDateTime.now());
            log.info("Paiement réussi pour la commande ID: {}", commandeId);
        }
        
        Commande updatedCommande = commandeRepository.save(commande);
        
        return convertToDTO(updatedCommande, produit);
    }
    
    /**
     * Annuler une commande
     * Seules les commandes EN_ATTENTE peuvent être annulées
     */
    public CommandeDTO annulerCommande(Long commandeId, String acheteurKeycloakId) {
        log.info("Annulation de la commande ID: {} par l'acheteur Keycloak ID: {}", commandeId, acheteurKeycloakId);
        
        Commande commande = commandeRepository.findById(commandeId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande", "id", commandeId));
        
        // Vérifier que c'est bien l'acheteur
        if (!commande.getAcheteurKeycloakId().equals(acheteurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à annuler cette commande");
        }
        
        // Vérifier que la commande est EN_ATTENTE
        if (commande.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new BusinessException("Seules les commandes EN_ATTENTE peuvent être annulées");
        }
        
        commande.setStatut(StatutCommande.ANNULEE);
        Commande updatedCommande = commandeRepository.save(commande);
        log.info("Commande annulée avec succès");
        
        Produit produit = produitRepository.findById(commande.getProduitId()).orElse(null);
        return convertToDTO(updatedCommande, produit);
    }
    
    /**
     * Récupérer une commande par ID
     */
    @Transactional(readOnly = true)
    public CommandeDTO getCommandeById(Long id) {
        log.info("Récupération de la commande ID: {}", id);
        
        Commande commande = commandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commande", "id", id));
        
        Produit produit = produitRepository.findById(commande.getProduitId()).orElse(null);
        return convertToDTO(commande, produit);
    }
    
    /**
     * Récupérer toutes les commandes d'un acheteur
     */
    @Transactional(readOnly = true)
    public List<CommandeDTO> getCommandesByAcheteur(String acheteurKeycloakId) {
        log.info("Récupération des commandes de l'acheteur Keycloak ID: {}", acheteurKeycloakId);
        
        return commandeRepository.findByAcheteurKeycloakIdOrderByDateCreationDesc(acheteurKeycloakId).stream()
                .map(commande -> {
                    Produit produit = produitRepository.findById(commande.getProduitId()).orElse(null);
                    return convertToDTO(commande, produit);
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Récupérer les commandes payées d'un acheteur (sa bibliothèque)
     */
    @Transactional(readOnly = true)
    public List<CommandeDTO> getBibliotheque(String acheteurKeycloakId) {
        log.info("Récupération de la bibliothèque de l'acheteur Keycloak ID: {}", acheteurKeycloakId);
        
        return commandeRepository.findByAcheteurKeycloakIdAndStatut(acheteurKeycloakId, StatutCommande.PAYEE).stream()
                .map(commande -> {
                    Produit produit = produitRepository.findById(commande.getProduitId()).orElse(null);
                    return convertToDTO(commande, produit);
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Vérifier si un acheteur peut télécharger un produit
     * (il doit avoir une commande PAYEE pour ce produit)
     */
    @Transactional(readOnly = true)
    public boolean peutTelecharger(String acheteurKeycloakId, Long produitId) {
        return commandeRepository.hasAlreadyPurchased(acheteurKeycloakId, produitId);
    }
    
    /**
     * Télécharger un produit
     * Règle : l'acheteur doit avoir une commande PAYEE pour ce produit
     */
    @Transactional(readOnly = true)
    public String telechargerProduit(Long produitId, String acheteurKeycloakId) {
        log.info("Téléchargement du produit ID: {} par l'acheteur Keycloak ID: {}", produitId, acheteurKeycloakId);
        
        // Vérifier que l'acheteur a acheté ce produit
        boolean aAchete = commandeRepository.hasAlreadyPurchased(acheteurKeycloakId, produitId);
        
        if (!aAchete) {
            throw new BusinessException("Vous devez acheter ce produit avant de pouvoir le télécharger");
        }
        
        // Récupérer le produit pour obtenir l'URL du fichier
        Produit produit = produitRepository.findById(produitId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", produitId));
        
        log.info("Téléchargement autorisé");
        return produit.getFichierUrl();
    }
    
    /**
     * Convertir une entité Commande en DTO
     */
    private CommandeDTO convertToDTO(Commande commande, Produit produit) {
        CommandeDTO dto = CommandeDTO.builder()
                .id(commande.getId())
                .acheteurKeycloakId(commande.getAcheteurKeycloakId())
                .produitId(commande.getProduitId())
                .montant(commande.getMontant())
                .statut(commande.getStatut())
                .dateCreation(commande.getDateCreation())
                .datePaiement(commande.getDatePaiement())
                .build();
        
        // Ajouter les informations du produit si disponible
        if (produit != null) {
            dto.setTitreProduit(produit.getTitre());
            dto.setTypeProduit(produit.getType());
            dto.setVendeurKeycloakId(produit.getVendeurKeycloakId());
        }
        
        return dto;
    }
}
