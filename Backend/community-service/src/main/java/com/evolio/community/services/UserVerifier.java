package com.evolio.community.services;

import com.evolio.community.clients.UserClient;
import com.evolio.community.dto.UserDTO;
import feign.FeignException;
import feign.RetryableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Vérifie l'utilisateur :
 *  - mode normal   : appel synchrone OpenFeign vers le MS user (GET /api/users/{id})
 *  - mode autonome : community-service fonctionne sans le MS user
 */
@Slf4j
@Service
public class UserVerifier {

    private final UserClient userClient;
    private final boolean userCheckEnabled;
    private final boolean fallbackWhenDown;
    private final List<String> adminIds;

    public UserVerifier(UserClient userClient,
                        @Value("${community.user-check.enabled:true}") boolean userCheckEnabled,
                        @Value("${community.user-check.fallback-when-down:false}") boolean fallbackWhenDown,
                        @Value("${community.admin-ids:}") String adminIds) {
        this.userClient = userClient;
        this.userCheckEnabled = userCheckEnabled;
        this.fallbackWhenDown = fallbackWhenDown;
        this.adminIds = Arrays.stream(adminIds.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public UserDTO verifierConnecte(UUID userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Vous devez etre connecte");
        }
        if (!userCheckEnabled) {
            return utilisateurLocal(userId);
        }
        try {
            UserDTO user = userClient.getUserById(userId);   // appel synchrone OpenFeign
            if (user == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur non connecte");
            }
            log.info("Utilisateur {} verifie aupres du MS user (role={})", userId, user.getRole());
            return user;
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable");
        } catch (RetryableException | FeignException.ServiceUnavailable e) {
            if (!fallbackWhenDown) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service user indisponible");
            }
            log.warn("MS user injoignable, passage en mode autonome pour l'utilisateur {}", userId);
            return utilisateurLocal(userId);

        } catch (FeignException.Forbidden e) {
            // MS user joint (appel Feign OK) mais il refuse de donner la fiche (403).
            // L'identité est déjà garantie par Keycloak + Gateway : on continue.
            log.warn("MS user joint mais refuse la fiche (403) pour {} : identite validee par Keycloak", userId);
            return utilisateurLocal(userId);
        } catch (FeignException e) {
            log.error("Erreur du MS user : {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Erreur du service user");
        }
    }

    public UserDTO verifierAdmin(UUID userId) {
        UserDTO user = verifierConnecte(userId);
        if (!isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Action reservee a l'admin");
        }
        return user;
    }

    public boolean isAdmin(UserDTO user) {
        return user != null && user.getRole() != null && user.getRole().toUpperCase().contains("ADMIN");
    }

    /** Utilisateur construit localement quand le MS user n'est pas utilisé */
    private UserDTO utilisateurLocal(UUID userId) {
        UserDTO u = new UserDTO();
        u.setId(userId);
        u.setUsername("Membre");
        u.setRole(adminIds.contains(userId.toString()) ? "ADMIN" : "USER");
        return u;
    }
}
