package com.evolio.marketplaceservice.service;

import com.evolio.marketplaceservice.dto.ProduitDTO;
import com.evolio.marketplaceservice.entity.Produit;
import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.entity.TypeProduit;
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
 * Service pour gérer la logique métier des produits
 * Gère le CRUD et le workflow des statuts (BROUILLON -> EN_ATTENTE -> PUBLIE/REFUSE)
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProduitService {
    
    private final ProduitRepository produitRepository;
    private final AvisRepository avisRepository;
    private final CommandeRepository commandeRepository;
    
    /**
     * Créer un nouveau produit (statut BROUILLON par défaut)
     * Seul un enseignant peut créer un produit
     * Note : La vérification du rôle TEACHER doit être faite par @PreAuthorize
     */
    public ProduitDTO creerProduit(ProduitDTO produitDTO) {
        log.info("Création d'un nouveau produit : {}", produitDTO.getTitre());
        
        Produit produit = Produit.builder()
                .vendeurKeycloakId(produitDTO.getVendeurKeycloakId())
                .titre(produitDTO.getTitre())
                .description(produitDTO.getDescription())
                .type(produitDTO.getType())
                .matiere(produitDTO.getMatiere())
                .niveau(produitDTO.getNiveau())
                .prix(produitDTO.getPrix())
                .fichierUrl(produitDTO.getFichierUrl())
                .statut(StatutProduit.BROUILLON) // Par défaut en BROUILLON
                .coursId(produitDTO.getCoursId())
                .build();
        
        Produit savedProduit = produitRepository.save(produit);
        log.info("Produit créé avec succès, ID: {}", savedProduit.getId());
        
        return convertToDTO(savedProduit);
    }
    
    /**
     * Modifier un produit
     * Règle : seul le vendeur peut modifier son produit, et uniquement s'il est en BROUILLON
     */
    public ProduitDTO modifierProduit(Long id, ProduitDTO produitDTO, String vendeurKeycloakId) {
        log.info("Modification du produit ID: {}", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier que c'est bien le vendeur
        if (!produit.getVendeurKeycloakId().equals(vendeurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à modifier ce produit");
        }
        
        // Vérifier que le produit est en BROUILLON
        if (produit.getStatut() != StatutProduit.BROUILLON) {
            throw new BusinessException("Seuls les produits en BROUILLON peuvent être modifiés");
        }
        
        // Mettre à jour les champs
        produit.setTitre(produitDTO.getTitre());
        produit.setDescription(produitDTO.getDescription());
        produit.setType(produitDTO.getType());
        produit.setMatiere(produitDTO.getMatiere());
        produit.setNiveau(produitDTO.getNiveau());
        produit.setPrix(produitDTO.getPrix());
        produit.setFichierUrl(produitDTO.getFichierUrl());
        produit.setCoursId(produitDTO.getCoursId());
        
        Produit updatedProduit = produitRepository.save(produit);
        log.info("Produit modifié avec succès");
        
        return convertToDTO(updatedProduit);
    }
    
    /**
     * Soumettre un produit pour validation (BROUILLON -> EN_ATTENTE)
     * Seul le vendeur peut soumettre son produit
     */
    public ProduitDTO soumettrePourValidation(Long id, String vendeurKeycloakId) {
        log.info("Soumission du produit ID: {} pour validation", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier que c'est bien le vendeur
        if (!produit.getVendeurKeycloakId().equals(vendeurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à soumettre ce produit");
        }
        
        // Vérifier que le produit est en BROUILLON
        if (produit.getStatut() != StatutProduit.BROUILLON) {
            throw new BusinessException("Seuls les produits en BROUILLON peuvent être soumis");
        }
        
        produit.setStatut(StatutProduit.EN_ATTENTE);
        Produit updatedProduit = produitRepository.save(produit);
        log.info("Produit soumis pour validation");
        
        return convertToDTO(updatedProduit);
    }
    
    /**
     * Valider un produit (EN_ATTENTE -> PUBLIE)
     * Seul un administrateur peut valider
     */
    public ProduitDTO validerProduit(Long id) {
        log.info("Validation du produit ID: {}", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier que le produit est EN_ATTENTE
        if (produit.getStatut() != StatutProduit.EN_ATTENTE) {
            throw new BusinessException("Seuls les produits EN_ATTENTE peuvent être validés");
        }
        
        produit.setStatut(StatutProduit.PUBLIE);
        Produit updatedProduit = produitRepository.save(produit);
        log.info("Produit validé et publié");
        
        return convertToDTO(updatedProduit);
    }
    
    /**
     * Refuser un produit (EN_ATTENTE -> REFUSE)
     * Seul un administrateur peut refuser
     */
    public ProduitDTO refuserProduit(Long id) {
        log.info("Refus du produit ID: {}", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier que le produit est EN_ATTENTE
        if (produit.getStatut() != StatutProduit.EN_ATTENTE) {
            throw new BusinessException("Seuls les produits EN_ATTENTE peuvent être refusés");
        }
        
        produit.setStatut(StatutProduit.REFUSE);
        Produit updatedProduit = produitRepository.save(produit);
        log.info("Produit refusé");
        
        return convertToDTO(updatedProduit);
    }
    
    /**
     * Archiver un produit (PUBLIE -> ARCHIVE)
     */
    public ProduitDTO archiverProduit(Long id, String vendeurKeycloakId) {
        log.info("Archivage du produit ID: {}", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier que c'est bien le vendeur
        if (!produit.getVendeurKeycloakId().equals(vendeurKeycloakId)) {
            throw new BusinessException("Vous n'êtes pas autorisé à archiver ce produit");
        }
        
        produit.setStatut(StatutProduit.ARCHIVE);
        Produit updatedProduit = produitRepository.save(produit);
        log.info("Produit archivé");
        
        return convertToDTO(updatedProduit);
    }
    
    /**
     * Récupérer un produit par ID
     * 
     * Règles de visibilité:
     * - Produit PUBLIE: accessible à tous
     * - Produit BROUILLON/EN_ATTENTE/REFUSE: accessible uniquement au propriétaire ou ADMIN
     * 
     * @param id ID du produit
     * @param currentUserKeycloakId Keycloak ID de l'utilisateur connecté (null si non-authentifié)
     * @param isAdmin true si l'utilisateur est ADMIN
     * @return Le DTO du produit
     * @throws ResourceNotFoundException si le produit n'existe pas ou n'est pas accessible
     */
    @Transactional(readOnly = true)
    public ProduitDTO getProduitById(Long id, String currentUserKeycloakId, boolean isAdmin) {
        log.info("Récupération du produit ID: {}", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        // Vérifier l'accès au produit
        if (produit.getStatut() != StatutProduit.PUBLIE) {
            // Produit privé: uniquement propriétaire ou ADMIN peuvent y accéder
            if (!isAdmin && (currentUserKeycloakId == null || !produit.getVendeurKeycloakId().equals(currentUserKeycloakId))) {
                throw new ResourceNotFoundException("Produit", "id", id);
            }
        }
        
        return convertToDTO(produit);
    }
    
    /**
     * DEPRECATED: Utiliser getProduitById(Long id, Long currentUserId, boolean isAdmin) à la place
     */
    @Deprecated
    @Transactional(readOnly = true)
    public ProduitDTO getProduitById(Long id) {
        log.info("Récupération du produit ID: {} (deprecated)", id);
        
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", "id", id));
        
        return convertToDTO(produit);
    }
    
    /**
     * Récupérer tous les produits publiés (catalogue)
     */
    @Transactional(readOnly = true)
    public List<ProduitDTO> getCatalogue() {
        log.info("Récupération du catalogue (produits publiés)");
        
        return produitRepository.findAllPublished().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Récupérer les produits d'un vendeur
     */
    @Transactional(readOnly = true)
    public List<ProduitDTO> getProduitsByVendeur(String vendeurKeycloakId) {
        log.info("Récupération des produits du vendeur Keycloak ID: {}", vendeurKeycloakId);
        
        return produitRepository.findByVendeurKeycloakId(vendeurKeycloakId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Récupérer les produits par statut
     */
    @Transactional(readOnly = true)
    public List<ProduitDTO> getProduitsByStatut(StatutProduit statut) {
        log.info("Récupération des produits avec statut: {}", statut);
        
        return produitRepository.findByStatut(statut).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Récupérer les produits par type
     */
    @Transactional(readOnly = true)
    public List<ProduitDTO> getProduitsByType(TypeProduit type) {
        log.info("Récupération des produits de type: {}", type);
        
        return produitRepository.findByStatutAndType(StatutProduit.PUBLIE, type).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Rechercher des produits par mot-clé dans le titre
     */
    @Transactional(readOnly = true)
    public List<ProduitDTO> rechercherProduits(String motCle) {
        log.info("Recherche de produits avec mot-clé: {}", motCle);
        
        return produitRepository.searchByTitre(motCle).stream()
                .filter(p -> p.getStatut() == StatutProduit.PUBLIE)
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    /**
     * Convertir une entité Produit en DTO
     */
    private ProduitDTO convertToDTO(Produit produit) {
        ProduitDTO dto = ProduitDTO.builder()
                .id(produit.getId())
                .vendeurKeycloakId(produit.getVendeurKeycloakId())
                .titre(produit.getTitre())
                .description(produit.getDescription())
                .type(produit.getType())
                .matiere(produit.getMatiere())
                .niveau(produit.getNiveau())
                .prix(produit.getPrix())
                .fichierUrl(produit.getFichierUrl())
                .statut(produit.getStatut())
                .coursId(produit.getCoursId())
                .dateCreation(produit.getDateCreation())
                .build();
        
        // Ajouter les informations calculées
        dto.setNoteMoyenne(avisRepository.calculateAverageRating(produit.getId()));
        dto.setNombreAvis(avisRepository.countByProduitId(produit.getId()));
        dto.setNombreVentes(commandeRepository.countSalesByProduit(produit.getId()));
        
        return dto;
    }
}
