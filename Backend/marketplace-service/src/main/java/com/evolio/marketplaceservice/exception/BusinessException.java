package com.evolio.marketplaceservice.exception;

/**
 * Exception levée quand une règle métier est violée
 * Par exemple : 
 * - Achat de son propre produit
 * - Achat en double du même produit
 * - Modification d'un produit non BROUILLON
 * - Avis sans achat préalable
 */
public class BusinessException extends RuntimeException {
    
    public BusinessException(String message) {
        super(message);
    }
    
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
