package com.evolio.marketplaceservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Service pour récupérer les informations de l'utilisateur connecté depuis le token JWT
 */
@Service
public class CurrentUserService {

    /**
     * Récupère l'ID de l'utilisateur connecté depuis le token JWT
     * @return L'ID de l'utilisateur (subject du JWT)
     */
    public String getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            Jwt jwt = (Jwt) authentication.getPrincipal();
            return jwt.getSubject(); // Le "sub" claim contient l'ID utilisateur Keycloak
        }
        
        throw new IllegalStateException("Utilisateur non authentifié ou token JWT invalide");
    }

    /**
     * Récupère l'email de l'utilisateur connecté depuis le token JWT
     * @return L'email de l'utilisateur
     */
    public String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            Jwt jwt = (Jwt) authentication.getPrincipal();
            return jwt.getClaim("email");
        }
        
        throw new IllegalStateException("Utilisateur non authentifié ou token JWT invalide");
    }

    /**
     * Récupère le nom complet de l'utilisateur connecté depuis le token JWT
     * @return Le nom de l'utilisateur
     */
    public String getCurrentUserName() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            Jwt jwt = (Jwt) authentication.getPrincipal();
            String preferredUsername = jwt.getClaim("preferred_username");
            return preferredUsername != null ? preferredUsername : jwt.getSubject();
        }
        
        throw new IllegalStateException("Utilisateur non authentifié ou token JWT invalide");
    }

    /**
     * Vérifie si l'utilisateur est authentifié
     * @return true si authentifié, false sinon
     */
    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && 
               authentication.isAuthenticated() && 
               authentication.getPrincipal() instanceof Jwt;
    }

    /**
     * Récupère le token JWT complet
     * @return Le token JWT
     */
    public Jwt getCurrentJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            return (Jwt) authentication.getPrincipal();
        }
        
        throw new IllegalStateException("Utilisateur non authentifié ou token JWT invalide");
    }

    /**
     * Vérifie si l'utilisateur a un rôle spécifique
     * @param role Le nom du rôle à vérifier (sans le préfixe ROLE_)
     * @return true si l'utilisateur a le rôle, false sinon
     */
    public boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
        }
        
        return false;
    }
}
