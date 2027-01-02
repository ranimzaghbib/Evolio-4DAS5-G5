package com.evolio.marketplaceservice.service;

import com.evolio.marketplaceservice.dto.AvisDTO;
import com.evolio.marketplaceservice.entity.Avis;
import com.evolio.marketplaceservice.entity.Produit;
import com.evolio.marketplaceservice.exception.BusinessException;
import com.evolio.marketplaceservice.exception.ResourceNotFoundException;
import com.evolio.marketplaceservice.repository.AvisRepository;
import com.evolio.marketplaceservice.repository.CommandeRepository;
import com.evolio.marketplaceservice.repository.ProduitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service pour gérer la logique métier des avis
 * Gère la création d'avis avec validation : achat requis, un seul avis par acheteur/produit
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AvisService {
    
    private final AvisRepository avisRepository;
    private final CommandeRepository commandeRepository;
    private final ProduitRepository produitRepository;
    
    /**
     * Créer un nouvel avis
     * Règles :
     * - L'acheteur doit avoir acheté le produit (commande PAYEE)
     * - Un seul avis par acheteur et par produit
     * - La note doit être entre 1 et 5
     */
    public AvisDTO creerAvis(AvisDTO avisDTO) {
        log.info("Création d'un avis pour le produit ID: {} par l'acheteur Keycloak ID: {}", 
                avisDTO.getProduitId(), avisDTO.getAcheteurKeycloakId());
        
        // Vérifier que le produit existe
        Produit produit = produitRepository.findById(avisDTO.getProduitId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", avisDTO.getProduitId()));
        
        // Vérifier que l'acheteur a acheté ce produit
        boolean aAchete = commandeRepository.hasAlreadyPurchased(
                avisDTO.getAcheteurKeycloakId(), 
                avisDTO.getProduitId()
        );
        
        if (!aAchete) {
            throw new BusinessException("Vous devez acheter ce produit avant de pouvoir laisser un avis");
        }
        
        // Vérifier que l'acheteur n'a pas déjà laissé un avis
        boolean dejaCommente = avisRepository.hasAlreadyReviewed(
                avisDTO.getAcheteurKeycloakId(), 
                avisDTO.getProduitId()
        );
        
        if (dejaCommente) {
            throw new BusinessException("Vous avez déjà laissé un avis pour ce produit");
        }
        
        // Créer l'avis
        Avis avis = Avis.builder()
                .produitId(avisDTO.getProduitId())
                .acheteurKeycloakId(avisDTO.getAcheteurKeycloakId())
                .note(avisDTO.getNote())
                .commentaire(avisDTO.getCommentaire())
                .build();
        
        Avis savedAvis = avisRepository.save(avis);
        log.info("Avis créé avec succès, ID: {}", savedAvis.getId());
        
        return convertToDTO(savedAvis, produit);
    }
    
    /**
     * Modifier un avis existant
     * Seul l'acheteur qui a créé l'avis peut le modifier
     */
    public AvisDTO modifierAvis(Long id, AvisDTO avisDTO, String acheteurKeycloakId) {
        log.info("Modification de l'avis ID: {}", id);
        
        Avis avis = avisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis", "id", id));
        
        // Vérifier que c'est bien l'acheteur qui a créé l'avis
        if (!avis.getAcheteurKeycloakId().equals(acheteurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à modifier cet avis");
        }
        
        // Mettre à jour l'avis
        avis.setNote(avisDTO.getNote());
        avis.setCommentaire(avisDTO.getCommentaire());
        
        Avis updatedAvis = avisRepository.save(avis);
        log.info("Avis modifié avec succès");
        
        Produit produit = produitRepository.findById(avis.getProduitId()).orElse(null);
        return convertToDTO(updatedAvis, produit);
    }
    
    /**
     * Supprimer un avis
     * Seul l'acheteur qui a créé l'avis peut le supprimer
     */
    public void supprimerAvis(Long id, String acheteurKeycloakId) {
        log.info("Suppression de l'avis ID: {}", id);
        
        Avis avis = avisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis", "id", id));
        
        // Vérifier que c'est bien l'acheteur qui a créé l'avis
        if (!avis.getAcheteurKeycloakId().equals(acheteurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à supprimer cet avis");
        }
        
        avisRepository.delete(avis);
        log.info("Avis supprimé avec succès");
    }
    
    /**
     * Récupérer un avis par ID
     */
    @Transactional(readOnly = true)
    public AvisDTO getAvisById(Long id) {
        log.info("Récupération de l'avis ID: {}", id);
        
        Avis avis = avisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Avis", "id", id));
        
        Produit produit = produitRepository.findById(avis.getProduitId()).orElse(null);
        return convertToDTO(avis, produit);
    }
    
    /**
     * Récupérer tous les avis d'un produit
     */
    @Transactional(readOnly = true)
    public List<AvisDTO> getAvisByProduit(Long produitId) {
        log.info("Récupération des avis du produit ID: {}", produitId);
        
        // Vérifier que le produit existe
        Produit produit = produitRepository.findById(produitId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", produitId));
        
        return avisRepository.findByProduitIdOrderByDateCreationDesc(produitId).stream()
                .map(avis -> convertToDTO(avis, produit))
                .collect(Collectors.toList());
    }
    
    /**
     * Récupérer tous les avis d'un acheteur
     */
    @Transactional(readOnly = true)
    public List<AvisDTO> getAvisByAcheteur(String acheteurKeycloakId) {
        log.info("Récupération des avis de l'acheteur Keycloak ID: {}", acheteurKeycloakId);
        
        return avisRepository.findByAcheteurKeycloakId(acheteurKeycloakId).stream()
                .map(avis -> {
                    Produit produit = produitRepository.findById(avis.getProduitId()).orElse(null);
                    return convertToDTO(avis, produit);
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Calculer la note moyenne d'un produit
     */
    @Transactional(readOnly = true)
    public Double getNoteMoyenne(Long produitId) {
        log.info("Calcul de la note moyenne du produit ID: {}", produitId);
        
        Double moyenne = avisRepository.calculateAverageRating(produitId);
        return moyenne != null ? moyenne : 0.0;
    }
    
    /**
     * Compter le nombre d'avis d'un produit
     */
    @Transactional(readOnly = true)
    public Long countAvisByProduit(Long produitId) {
        return avisRepository.countByProduitId(produitId);
    }
    
    /**
     * Vérifier si un acheteur peut laisser un avis pour un produit
     * (il doit avoir acheté le produit et ne pas avoir déjà laissé d'avis)
     */
    @Transactional(readOnly = true)
    public boolean peutLaisserAvis(String acheteurKeycloakId, Long produitId) {
        boolean aAchete = commandeRepository.hasAlreadyPurchased(acheteurKeycloakId, produitId);
        boolean dejaCommente = avisRepository.hasAlreadyReviewed(acheteurKeycloakId, produitId);
        
        return aAchete && !dejaCommente;
    }
    
    /**
     * Convertir une entité Avis en DTO
     */
    private AvisDTO convertToDTO(Avis avis, Produit produit) {
        AvisDTO dto = AvisDTO.builder()
                .id(avis.getId())
                .produitId(avis.getProduitId())
                .acheteurKeycloakId(avis.getAcheteurKeycloakId())
                .note(avis.getNote())
                .commentaire(avis.getCommentaire())
                .dateCreation(avis.getDateCreation())
                .build();
        
        // Ajouter le titre du produit si disponible
        if (produit != null) {
            dto.setTitreProduit(produit.getTitre());
        }
        
        return dto;
    }
}
