package com.evolio.marketplaceservice.repository;

import com.evolio.marketplaceservice.entity.Commande;
import com.evolio.marketplaceservice.entity.StatutCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository pour gérer les opérations sur les commandes
 * Fournit des méthodes pour rechercher les commandes par acheteur, produit, statut
 */
@Repository
public interface CommandeRepository extends JpaRepository<Commande, Long> {
    
    // Rechercher toutes les commandes d'un acheteur (UUID Keycloak)
    List<Commande> findByAcheteurKeycloakIdOrderByDateCreationDesc(String acheteurKeycloakId);
    
    // Rechercher les commandes d'un acheteur par statut (UUID Keycloak)
    List<Commande> findByAcheteurKeycloakIdAndStatut(String acheteurKeycloakId, StatutCommande statut);
    
    // Rechercher les commandes par produit
    List<Commande> findByProduitId(Long produitId);
    
    // Rechercher les commandes par statut
    List<Commande> findByStatut(StatutCommande statut);
    
    // Vérifier si un acheteur a déjà acheté un produit (commande PAYEE) - UUID Keycloak
    @Query("SELECT COUNT(c) > 0 FROM Commande c WHERE c.acheteurKeycloakId = :acheteurKeycloakId AND c.produitId = :produitId AND c.statut = 'PAYEE'")
    boolean hasAlreadyPurchased(@Param("acheteurKeycloakId") String acheteurKeycloakId, @Param("produitId") Long produitId);
    
    // Trouver une commande payée pour un acheteur et un produit (pour vérification d'achat) - UUID Keycloak
    @Query("SELECT c FROM Commande c WHERE c.acheteurKeycloakId = :acheteurKeycloakId AND c.produitId = :produitId AND c.statut = 'PAYEE'")
    Optional<Commande> findPaidCommandeByAcheteurAndProduit(@Param("acheteurKeycloakId") String acheteurKeycloakId, @Param("produitId") Long produitId);
    
    // Compter le nombre de ventes d'un produit (commandes PAYEE)
    @Query("SELECT COUNT(c) FROM Commande c WHERE c.produitId = :produitId AND c.statut = 'PAYEE'")
    Long countSalesByProduit(@Param("produitId") Long produitId);
    
    // Calculer le revenu total d'un vendeur (via ses produits) - UUID Keycloak
    @Query("SELECT SUM(c.montant) FROM Commande c WHERE c.produitId IN " +
           "(SELECT p.id FROM Produit p WHERE p.vendeurKeycloakId = :vendeurKeycloakId) AND c.statut = 'PAYEE'")
    Double calculateVendeurRevenue(@Param("vendeurKeycloakId") String vendeurKeycloakId);
}
