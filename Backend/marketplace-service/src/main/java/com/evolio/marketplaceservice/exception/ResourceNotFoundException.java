package com.evolio.marketplaceservice.exception;

/**
 * Exception levée quand une ressource demandée n'est pas trouvée
 * Par exemple : produit, commande ou avis inexistant
 */
public class ResourceNotFoundException extends RuntimeException {
    
    public ResourceNotFoundException(String message) {
        super(message);
    }
    
    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s non trouvé(e) avec %s : '%s'", resourceName, fieldName, fieldValue));
    }
}
