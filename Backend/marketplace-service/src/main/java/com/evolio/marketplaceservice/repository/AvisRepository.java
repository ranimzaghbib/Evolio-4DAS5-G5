package com.evolio.marketplaceservice.repository;

import com.evolio.marketplaceservice.entity.Avis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository pour gérer les opérations sur les avis
 * Fournit des méthodes pour rechercher les avis par produit, acheteur
 */
@Repository
public interface AvisRepository extends JpaRepository<Avis, Long> {
    
    // Rechercher tous les avis d'un produit
    List<Avis> findByProduitIdOrderByDateCreationDesc(Long produitId);
    
    // Rechercher tous les avis d'un acheteur (UUID Keycloak)
    List<Avis> findByAcheteurKeycloakId(String acheteurKeycloakId);
    
    // Vérifier si un acheteur a déjà laissé un avis pour un produit (UUID Keycloak)
    @Query("SELECT COUNT(a) > 0 FROM Avis a WHERE a.acheteurKeycloakId = :acheteurKeycloakId AND a.produitId = :produitId")
    boolean hasAlreadyReviewed(@Param("acheteurKeycloakId") String acheteurKeycloakId, @Param("produitId") Long produitId);
    
    // Trouver un avis spécifique (acheteur + produit) - UUID Keycloak
    Optional<Avis> findByAcheteurKeycloakIdAndProduitId(String acheteurKeycloakId, Long produitId);
    
    // Calculer la note moyenne d'un produit
    @Query("SELECT AVG(a.note) FROM Avis a WHERE a.produitId = :produitId")
    Double calculateAverageRating(@Param("produitId") Long produitId);
    
    // Compter le nombre d'avis d'un produit
    @Query("SELECT COUNT(a) FROM Avis a WHERE a.produitId = :produitId")
    Long countByProduitId(@Param("produitId") Long produitId);
    
    // Rechercher les avis par note
    List<Avis> findByNote(Integer note);
    
    // Rechercher les meilleurs avis (note >= 4) pour un produit
    @Query("SELECT a FROM Avis a WHERE a.produitId = :produitId AND a.note >= 4 ORDER BY a.dateCreation DESC")
    List<Avis> findTopRatedByProduit(@Param("produitId") Long produitId);
}
