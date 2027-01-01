package tn.esprit.userservice.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import lombok.extern.slf4j.Slf4j;
import tn.esprit.userservice.Dto.RegisterRequestDTO;
import tn.esprit.userservice.Exceptions.ConflictException;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Exceptions.ServiceUnavailableException;

/**
 * Creates accounts with the Keycloak admin API, using the evolio-registration
 * client (service account with the realm-management "manage-users" role).
 */
@Slf4j
@Service
public class KeycloakRegistrationService implements RegistrationService {

    static final String EMAIL_USED = "Email already used by another account";
    static final String UNAVAILABLE = "Account creation is not available right now";

    private final RestClient http = RestClient.create();
    private final String realmUrl;
    private final String adminUrl;
    private final String clientId;
    private final String clientSecret;
    private final ApplicationEventPublisher events;

    public KeycloakRegistrationService(
            @Value("${keycloak.url:http://localhost:9090}") String url,
            @Value("${keycloak.realm:Evolio}") String realm,
            @Value("${keycloak.registration.client-id:evolio-registration}") String clientId,
            @Value("${keycloak.registration.client-secret}") String clientSecret,
            ApplicationEventPublisher events) {

        this.realmUrl = url + "/realms/" + realm;
        this.adminUrl = url + "/admin/realms/" + realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.events = events;
    }

    @Override
    public void register(RegisterRequestDTO dto) {

        String email = dto.email().trim().toLowerCase(Locale.ROOT);
        Map<String, Object> user = Map.of(
                "username", email,
                "email", email,
                "firstName", dto.firstName().trim(),
                "lastName", dto.lastName().trim(),
                "enabled", true,
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", dto.password(),
                        "temporary", false
                ))
        );

        String token = adminToken();
        try {
            http.post()
                    .uri(adminUrl + "/users")
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(user)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictException(EMAIL_USED);
            }
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                // Keycloak refuses the password (realm password policy) or a field
                throw new InvalidRequestException(passwordOrFieldMessage(e.getResponseBodyAsString()));
            }
            throw unavailable(e);
        } catch (RestClientException e) {
            throw unavailable(e);
        }
        // Compte créé : l'email de bienvenue part en arrière-plan (WelcomeEmailListener)
        events.publishEvent(new AccountCreatedEvent(email, dto.firstName().trim()));
    }

    private String adminToken() {

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        try {
            Map<String, Object> body = http.post()
                    .uri(realmUrl + "/protocol/openid-connect/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            Object token = body == null ? null : body.get("access_token");
            if (token == null) {
                throw new ServiceUnavailableException(UNAVAILABLE, null);
            }
            return token.toString();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private static String passwordOrFieldMessage(String body) {
        return body != null && body.toLowerCase(Locale.ROOT).contains("password")
                ? "This password is not accepted. Use at least 8 characters"
                : "Some information is not valid";
    }

    private static ServiceUnavailableException unavailable(Exception e) {
        log.error("Keycloak account creation failed: {}", e.getMessage());
        return new ServiceUnavailableException(UNAVAILABLE, e);
    }
}
