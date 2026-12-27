package tn.esprit.userservice.Security;

import java.util.Optional;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tn.esprit.userservice.Entities.AccountStatus;
import tn.esprit.userservice.Repositories.CertificateRepository;
import tn.esprit.userservice.Repositories.PublicPortfolioRepository;
import tn.esprit.userservice.Repositories.SkillRepository;
import tn.esprit.userservice.Repositories.UserRepository;

/**
 * Ownership rules, used in @PreAuthorize as "@access...":
 * a user may only act on their own data; an ADMIN may act on anyone's.
 * The current user is found from the token (sub = keycloakId), never from
 * the request. A disabled account owns nothing.
 *
 * When the target does not exist, access is granted so that the service
 * answers 404 as before.
 */
@Component("access")
@RequiredArgsConstructor
public class AccessGuard {

    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final CertificateRepository certificateRepository;
    private final PublicPortfolioRepository portfolioRepository;

    /** The user is the current user, or the current user is ADMIN. */
    public boolean isUser(UUID userId) {
        return isAdmin() || currentUser().map(id -> id.equals(userId)).orElse(false);
    }

    public boolean ownsSkill(UUID skillId) {
        return owns(skillRepository.findOwnerId(skillId));
    }

    public boolean ownsCertificate(UUID certificateId) {
        return owns(certificateRepository.findOwnerId(certificateId));
    }

    public boolean ownsPortfolio(UUID portfolioId) {
        return owns(portfolioRepository.findOwnerId(portfolioId));
    }

    /** Id of the current user in the database; 403 if unknown or disabled. */
    public UUID currentUserId() {
        return currentUser().orElseThrow(() ->
                new AccessDeniedException("Unknown or disabled account"));
    }

    private boolean owns(Optional<UUID> ownerId) {
        return ownerId.isEmpty() || isUser(ownerId.get());
    }

    private Optional<UUID> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return Optional.empty();
        }
        return userRepository.findByKeycloakId(jwt.getSubject())
                .filter(user -> user.getStatut() == AccountStatus.ACTIF)
                .map(user -> user.getId());
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
