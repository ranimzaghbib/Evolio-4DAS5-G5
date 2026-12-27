package tn.esprit.userservice.Service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tn.esprit.userservice.Entities.PasswordResetToken;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Exceptions.ServiceUnavailableException;
import tn.esprit.userservice.Repositories.PasswordResetTokenRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-23T10:00:00Z");
    private static final KeycloakAccountClient.Account RANIM =
            new KeycloakAccountClient.Account("kc-1", "ranim@example.com", "Ranim");

    private PasswordResetTokenRepository tokens;
    private KeycloakAccountClient keycloak;
    private PasswordResetMailer mailer;
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        tokens = mock(PasswordResetTokenRepository.class);
        keycloak = mock(KeycloakAccountClient.class);
        mailer = mock(PasswordResetMailer.class);
        service = new PasswordResetService(tokens, keycloak, mailer, "http://localhost:5500/",
                Duration.ofMinutes(30), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void sendsALinkWhoseTokenIsOnlyStoredHashed() {
        when(keycloak.findEnabledByEmail("ranim@example.com")).thenReturn(Optional.of(RANIM));
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(true);

        service.requestReset("  Ranim@Example.com ");

        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(eq("ranim@example.com"), eq("Ranim"), link.capture(), eq(30L));
        assertThat(link.getValue()).startsWith("http://localhost:5500/user-service/reset-password.html?token=");
        String token = link.getValue().substring(link.getValue().indexOf("token=") + 6);
        assertThat(token).hasSizeGreaterThanOrEqualTo(43); // 32 octets aléatoires

        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).isEqualTo(PasswordResetService.hash(token)).isNotEqualTo(token);
        assertThat(saved.getValue().getKeycloakUserId()).isEqualTo("kc-1");
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        verify(tokens).deleteByEmail("ranim@example.com"); // l'ancien lien ne sert plus
    }

    @Test
    void unknownEmailSendsNothingAndDoesNotFail() {
        when(keycloak.findEnabledByEmail("nobody@example.com")).thenReturn(Optional.empty());

        service.requestReset("nobody@example.com");

        verify(mailer, never()).send(anyString(), anyString(), anyString(), anyLong());
        verify(tokens, never()).save(any());
    }

    @Test
    void secondRequestWithinAMinuteIsIgnored() {
        when(tokens.existsByEmailAndCreatedAtAfter("ranim@example.com", NOW.minus(Duration.ofMinutes(1)))).thenReturn(true);

        service.requestReset("ranim@example.com");

        verify(keycloak, never()).findEnabledByEmail(anyString());
        verify(mailer, never()).send(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void mailFailureRemovesTheTokenAndReports503() {
        when(keycloak.findEnabledByEmail("ranim@example.com")).thenReturn(Optional.of(RANIM));
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(false);

        assertThatThrownBy(() -> service.requestReset("ranim@example.com"))
                .isInstanceOf(ServiceUnavailableException.class);
        verify(tokens).delete(any(PasswordResetToken.class));
    }

    @Test
    void validTokenChangesThePasswordOnce() {
        when(tokens.findByTokenHash(PasswordResetService.hash("good"))).thenReturn(Optional.of(token(NOW.plusSeconds(60))));

        assertThat(service.isValid("good")).isTrue();
        service.resetPassword("good", "NouveauMdp-2026");

        verify(keycloak).resetPassword("kc-1", "NouveauMdp-2026");
        verify(tokens).deleteByEmail("ranim@example.com");
    }

    @Test
    void expiredOrUnknownTokenIsRefused() {
        when(tokens.findByTokenHash(PasswordResetService.hash("old"))).thenReturn(Optional.of(token(NOW.minusSeconds(1))));

        assertThat(service.isValid("old")).isFalse();
        assertThat(service.isValid("missing")).isFalse();
        assertThat(service.isValid(null)).isFalse();
        assertThatThrownBy(() -> service.resetPassword("old", "NouveauMdp-2026"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage(PasswordResetService.INVALID_LINK);
        verify(keycloak, never()).resetPassword(anyString(), anyString());
    }

    private static PasswordResetToken token(Instant expiresAt) {
        PasswordResetToken t = new PasswordResetToken();
        t.setEmail("ranim@example.com");
        t.setKeycloakUserId("kc-1");
        t.setCreatedAt(NOW.minusSeconds(300));
        t.setExpiresAt(expiresAt);
        return t;
    }
}
