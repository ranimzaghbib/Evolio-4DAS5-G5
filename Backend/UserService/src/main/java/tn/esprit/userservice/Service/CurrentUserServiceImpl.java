package tn.esprit.userservice.Service;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import tn.esprit.userservice.Dto.UserResponseDTO;
import tn.esprit.userservice.Entities.AccountStatus;
import tn.esprit.userservice.Entities.User;
import tn.esprit.userservice.Exceptions.AccountDisabledException;
import tn.esprit.userservice.Exceptions.ConflictException;
import tn.esprit.userservice.Mapper.UserMapper;
import tn.esprit.userservice.Repositories.UserRepository;

/**
 * Not @Transactional on purpose: when two first requests arrive together, the
 * failed insert must be rolled back before the existing user is read again.
 */
@Service
@RequiredArgsConstructor
public class CurrentUserServiceImpl implements CurrentUserService {

    private final UserRepository userRepository;

    @Override
    public UserResponseDTO getOrCreate(Jwt jwt) {

        User user = userRepository.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> create(jwt));

        if (user.getStatut() != AccountStatus.ACTIF) {
            throw new AccountDisabledException("This account is disabled");
        }

        return UserMapper.toResponse(user);
    }

    private User create(Jwt jwt) {

        User user = new User();
        user.setKeycloakId(jwt.getSubject());
        user.setEmail(requiredClaim(jwt, "email"));
        user.setPrenom(requiredClaim(jwt, "given_name"));
        user.setNom(requiredClaim(jwt, "family_name"));
        user.setEmailVerified(
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
        );

        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            return resolveDuplicate(user, ex);
        }
    }

    private User resolveDuplicate(User user, DataIntegrityViolationException ex) {

        // A parallel request already created this user
        return userRepository.findByKeycloakId(user.getKeycloakId())
                .orElseThrow(() -> {
                    // Never linked automatically: the email alone does not
                    // prove that both accounts belong to the same person
                    if (userRepository.existsByEmail(user.getEmail())) {
                        return new ConflictException(
                                "Email already used by another account");
                    }
                    return ex;
                });
    }

    private String requiredClaim(Jwt jwt, String name) {

        String value = jwt.getClaimAsString(name);

        if (value == null || value.isBlank()) {
            throw new ConflictException(
                    "Incomplete Keycloak profile, missing: " + name);
        }

        return value;
    }
}
