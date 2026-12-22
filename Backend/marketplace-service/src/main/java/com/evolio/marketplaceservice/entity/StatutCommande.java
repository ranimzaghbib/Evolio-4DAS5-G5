package com.evolio.marketplaceservice.entity;

/**
 * Énumération des statuts possibles d'une commande
 * 
 * Workflow normal:
 * EN_ATTENTE -> PAYEE (succès du paiement)
 * EN_ATTENTE -> ECHOUEE (échec du paiement)
 * 
 * Peut aussi être ANNULEE par l'utilisateur
 */
public enum StatutCommande {
    EN_ATTENTE,     // Commande créée mais pas encore payée
    PAYEE,          // Paiement réussi, produit accessible
    ECHOUEE,        // Échec du paiement
    ANNULEE         // Commande annulée par l'utilisateur
}
