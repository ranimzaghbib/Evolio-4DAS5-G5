package tn.esprit.userservice.Service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;

import tn.esprit.userservice.Dto.UserResponseDTO;
import tn.esprit.userservice.Entities.AccountStatus;
import tn.esprit.userservice.Entities.User;
import tn.esprit.userservice.Exceptions.AccountDisabledException;
import tn.esprit.userservice.Exceptions.ConflictException;
import tn.esprit.userservice.Repositories.UserRepository;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceImplTest {

    private static final String SUBJECT = "kc-1";
    private static final String EMAIL = "ranim@example.com";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserServiceImpl service;

    @Test
    void returnsTheExistingUserWithoutSaving() {
        User user = existingUser(AccountStatus.ACTIF);
        when(userRepository.findByKeycloakId(SUBJECT)).thenReturn(Optional.of(user));

        assertThat(service.getOrCreate(jwt(null)).id()).isEqualTo(user.getId());

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void createsTheUserFromTheTokenOnFirstLogin() {
        when(userRepository.findByKeycloakId(SUBJECT)).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        UserResponseDTO result = service.getOrCreate(jwt(null));

        assertThat(result.email()).isEqualTo(EMAIL);
        assertThat(result.prenom()).isEqualTo("Ranim");
        assertThat(result.nom()).isEqualTo("Ben Ali");
        assertThat(result.statut()).isEqualTo("ACTIF");
        verify(userRepository).saveAndFlush(
                argThat(user -> SUBJECT.equals(user.getKeycloakId())));
    }

    @Test
    void returnsTheUserCreatedByAParallelRequest() {
        User user = existingUser(AccountStatus.ACTIF);
        when(userRepository.findByKeycloakId(SUBJECT))
                .thenReturn(Optional.empty(), Optional.of(user));
        when(userRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThat(service.getOrCreate(jwt(null)).id()).isEqualTo(user.getId());
    }

    @Test
    void refusesAnEmailThatBelongsToAnotherAccount() {
        when(userRepository.findByKeycloakId(SUBJECT)).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.getOrCreate(jwt(null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email already used");
    }

    @Test
    void doesNotHideOtherDatabaseErrors() {
        var error = new DataIntegrityViolationException("other");
        when(userRepository.findByKeycloakId(SUBJECT)).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any())).thenThrow(error);

        assertThatThrownBy(() -> service.getOrCreate(jwt(null))).isSameAs(error);
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "given_name", "family_name"})
    void refusesAnIncompleteProfile(String missingClaim) {
        when(userRepository.findByKeycloakId(SUBJECT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getOrCreate(jwt(missingClaim)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining(missingClaim);

        verify(userRepository, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @EnumSource(value = AccountStatus.class, names = {"DESACTIVE", "SUPPRIME"})
    void refusesADisabledAccount(AccountStatus status) {
        when(userRepository.findByKeycloakId(SUBJECT))
                .thenReturn(Optional.of(existingUser(status)));

        assertThatThrownBy(() -> service.getOrCreate(jwt(null)))
                .isInstanceOf(AccountDisabledException.class);
    }

    private static User existingUser(AccountStatus status) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setKeycloakId(SUBJECT);
        user.setEmail(EMAIL);
        user.setStatut(status);
        return user;
    }

    private static Jwt jwt(String missingClaim) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(SUBJECT)
                .claim("email", EMAIL)
                .claim("given_name", "Ranim")
                .claim("family_name", "Ben Ali");
        if (missingClaim != null) {
            builder.claims(claims -> claims.remove(missingClaim));
        }
        return builder.build();
    }
}
