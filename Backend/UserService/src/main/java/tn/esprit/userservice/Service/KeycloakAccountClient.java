package tn.esprit.userservice.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import lombok.extern.slf4j.Slf4j;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Exceptions.ServiceUnavailableException;

/**
 * Keycloak admin API calls used by "mot de passe oublié", with the evolio-registration
 * client (service account with the realm-management "manage-users" role).
 */
@Slf4j
@Component
public class KeycloakAccountClient {

    static final String UNAVAILABLE = "Password reset is not available right now";
    static final String PASSWORD_REFUSED = "This password is not accepted. Use at least 8 characters";

    /** Account found in Keycloak */
    public record Account(String id, String email, String firstName) { }

    private final RestClient http = RestClient.create();
    private final String realmUrl;
    private final String adminUrl;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAccountClient(
            @Value("${keycloak.url:http://localhost:9090}") String url,
            @Value("${keycloak.realm:Evolio}") String realm,
            @Value("${keycloak.registration.client-id:evolio-registration}") String clientId,
            @Value("${keycloak.registration.client-secret}") String clientSecret) {

        this.realmUrl = url + "/realms/" + realm;
        this.adminUrl = url + "/admin/realms/" + realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** The enabled account with exactly this email, if any */
    public Optional<Account> findEnabledByEmail(String email) {

        String token = adminToken();
        try {
            List<Map<String, Object>> users = http.get()
                    .uri(adminUrl + "/users?exact=true&email={email}", email)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<Map<String, Object>>>() { });

            return (users == null ? List.<Map<String, Object>>of() : users).stream()
                    .filter(u -> Boolean.TRUE.equals(u.get("enabled")))
                    .filter(u -> email.equalsIgnoreCase(String.valueOf(u.get("email"))))
                    .findFirst()
                    .map(u -> new Account(
                            String.valueOf(u.get("id")),
                            String.valueOf(u.get("email")).toLowerCase(Locale.ROOT),
                            u.get("firstName") == null ? "" : String.valueOf(u.get("firstName"))));
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    /** Replaces the password, then closes the account's open sessions */
    public void resetPassword(String userId, String password) {

        String token = adminToken();
        try {
            http.put()
                    .uri(adminUrl + "/users/{id}/reset-password", userId)
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("type", "password", "value", password, "temporary", false))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new InvalidRequestException(PASSWORD_REFUSED); // politique de mot de passe du realm
            }
            throw unavailable(e);
        } catch (RestClientException e) {
            throw unavailable(e);
        }

        try {
            http.post()
                    .uri(adminUrl + "/users/{id}/logout", userId)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            // le mot de passe est changé : ne pas faire échouer la demande pour ça
            log.warn("Could not close the sessions of {} after a password reset: {}", userId, e.getMessage());
        }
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

    private static ServiceUnavailableException unavailable(Exception e) {
        log.error("Keycloak password reset call failed: {}", e.getMessage());
        return new ServiceUnavailableException(UNAVAILABLE, e);
    }
}
