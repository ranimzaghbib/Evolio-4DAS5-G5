package tn.esprit.userservice.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import lombok.extern.slf4j.Slf4j;
import tn.esprit.userservice.Entities.PasswordResetToken;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Exceptions.ServiceUnavailableException;
import tn.esprit.userservice.Repositories.PasswordResetTokenRepository;

/**
 * "Mot de passe oublié" :
 * 1. requestReset : envoie par email un lien à usage unique (réponse identique que le compte existe ou non) ;
 * 2. resetPassword : vérifie le lien et change le mot de passe dans Keycloak.
 */
@Slf4j
@Service
public class PasswordResetService {

    static final String INVALID_LINK = "This reset link is invalid or has expired";
    static final String MAIL_UNAVAILABLE = "Emails cannot be sent right now";
    /** Une seule demande par minute et par email, pour ne pas inonder une boîte */
    static final Duration COOLDOWN = Duration.ofMinutes(1);

    private final PasswordResetTokenRepository tokens;
    private final KeycloakAccountClient keycloak;
    private final PasswordResetMailer mailer;
    private final String frontendUrl;
    private final Duration validity;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public PasswordResetService(PasswordResetTokenRepository tokens, KeycloakAccountClient keycloak, PasswordResetMailer mailer,
                                @Value("${app.frontend-url}") String frontendUrl,
                                @Value("${app.password-reset.validity:30m}") Duration validity) {
        this(tokens, keycloak, mailer, frontendUrl, validity, Clock.systemUTC());
    }

    PasswordResetService(PasswordResetTokenRepository tokens, KeycloakAccountClient keycloak, PasswordResetMailer mailer,
                         String frontendUrl, Duration validity, Clock clock) {
        this.tokens = tokens;
        this.keycloak = keycloak;
        this.mailer = mailer;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.validity = validity;
        this.clock = clock;
    }

    public void requestReset(String rawEmail) {

        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        tokens.deleteExpired(now);

        if (tokens.existsByEmailAndCreatedAtAfter(email, now.minus(COOLDOWN))) {
            return; // un email vient déjà de partir
        }
        Optional<KeycloakAccountClient.Account> account = keycloak.findEnabledByEmail(email);
        if (account.isEmpty()) {
            log.info("Password reset asked for an unknown or disabled account");
            return; // même réponse : on ne révèle pas quels emails ont un compte
        }

        String token = newToken();
        tokens.deleteByEmail(email); // seul le dernier lien reste valable
        PasswordResetToken saved = new PasswordResetToken();
        saved.setTokenHash(hash(token));
        saved.setEmail(email);
        saved.setKeycloakUserId(account.get().id());
        saved.setCreatedAt(now);
        saved.setExpiresAt(now.plus(validity));
        tokens.save(saved);

        String link = UriComponentsBuilder.fromUriString(frontendUrl + "/user-service/reset-password.html")
                .queryParam("token", token)
                .build().toUriString();
        if (!mailer.send(email, account.get().firstName(), link, validity.toMinutes())) {
            tokens.delete(saved);
            throw new ServiceUnavailableException(MAIL_UNAVAILABLE, null);
        }
    }

    /** true si le lien peut encore servir (la page l'indique avant que l'utilisateur tape un mot de passe) */
    public boolean isValid(String token) {
        return find(token).isPresent();
    }

    public void resetPassword(String token, String password) {

        PasswordResetToken saved = find(token).orElseThrow(() -> new InvalidRequestException(INVALID_LINK));
        keycloak.resetPassword(saved.getKeycloakUserId(), password);
        tokens.deleteByEmail(saved.getEmail()); // lien utilisé : il ne sert plus
    }

    private Optional<PasswordResetToken> find(String token) {
        if (token == null || token.isBlank() || token.length() > 100) {
            return Optional.empty();
        }
        return tokens.findByTokenHash(hash(token.trim()))
                .filter(t -> t.getExpiresAt().isAfter(clock.instant()));
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
