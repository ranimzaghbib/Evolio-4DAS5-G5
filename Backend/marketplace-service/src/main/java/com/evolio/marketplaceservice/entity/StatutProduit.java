package com.evolio.marketplaceservice.entity;

/**
 * Énumération des statuts possibles d'un produit dans son cycle de vie
 * 
 * Workflow:
 * BROUILLON -> EN_ATTENTE -> PUBLIE (ou REFUSE)
 * Un produit peut aussi être ARCHIVE quand il n'est plus disponible
 */
public enum StatutProduit {
    BROUILLON,      // Produit en cours de création par l'enseignant (modifiable)
    EN_ATTENTE,     // Produit soumis pour validation par l'administrateur
    PUBLIE,         // Produit validé et visible dans le catalogue
    REFUSE,         // Produit refusé par l'administrateur
    ARCHIVE         // Produit retiré du catalogue (ne peut plus être acheté)
}
