package com.evolio.marketplaceservice.repository;

import com.evolio.marketplaceservice.entity.Produit;
import com.evolio.marketplaceservice.entity.StatutProduit;
import com.evolio.marketplaceservice.entity.TypeProduit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository pour gérer les opérations sur les produits
 * Fournit des méthodes de recherche personnalisées
 */
@Repository
public interface ProduitRepository extends JpaRepository<Produit, Long> {
    
    // Rechercher les produits par vendeur
    List<Produit> findByVendeurId(Long vendeurId);
    
    // Rechercher les produits par statut
    List<Produit> findByStatut(StatutProduit statut);
    
    // Rechercher les produits publiés (catalogue visible par les apprenants)
    List<Produit> findByStatutOrderByDateCreationDesc(StatutProduit statut);
    
    // Rechercher les produits par type
    List<Produit> findByType(TypeProduit type);
    
    // Rechercher les produits publiés par type
    List<Produit> findByStatutAndType(StatutProduit statut, TypeProduit type);
    
    // Rechercher les produits par matière
    List<Produit> findByMatiereContainingIgnoreCase(String matiere);
    
    // Rechercher les produits publiés par matière
    @Query("SELECT p FROM Produit p WHERE p.statut = 'PUBLIE' AND LOWER(p.matiere) LIKE LOWER(CONCAT('%', :matiere, '%'))")
    List<Produit> findPublishedByMatiere(@Param("matiere") String matiere);
    
    // Rechercher les produits par titre
    @Query("SELECT p FROM Produit p WHERE LOWER(p.titre) LIKE LOWER(CONCAT('%', :titre, '%'))")
    List<Produit> searchByTitre(@Param("titre") String titre);
    
    // Rechercher les produits publiés (catalogue complet)
    @Query("SELECT p FROM Produit p WHERE p.statut = 'PUBLIE' ORDER BY p.dateCreation DESC")
    List<Produit> findAllPublished();
    
    // Compter les produits d'un vendeur par statut
    @Query("SELECT COUNT(p) FROM Produit p WHERE p.vendeurId = :vendeurId AND p.statut = :statut")
    Long countByVendeurIdAndStatut(@Param("vendeurId") Long vendeurId, @Param("statut") StatutProduit statut);
}
