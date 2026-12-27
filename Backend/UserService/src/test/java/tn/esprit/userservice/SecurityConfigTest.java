package tn.esprit.userservice;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tn.esprit.userservice.Controllers.PasswordResetController;
import tn.esprit.userservice.Controllers.RegistrationController;
import tn.esprit.userservice.Controllers.UserController;
import tn.esprit.userservice.Exceptions.AccountDisabledException;
import tn.esprit.userservice.Exceptions.ConflictException;
import tn.esprit.userservice.Security.AccessGuard;
import tn.esprit.userservice.Service.CurrentUserService;
import tn.esprit.userservice.Service.PasswordResetService;
import tn.esprit.userservice.Service.RegistrationService;
import tn.esprit.userservice.Service.UserService;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses a small local issuer instead of Keycloak, so that real signed tokens go
 * through the real validation (signature, issuer, audience, expiry).
 */
@WebMvcTest({UserController.class, RegistrationController.class, PasswordResetController.class})
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class SecurityConfigTest {

    private static final RSAKey KEY = newKey();
    private static final HttpServer ISSUER_SERVER = startIssuer();
    private static final String ISSUER = issuerUrl(ISSUER_SERVER);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private RegistrationService registrationService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    // Ownership rules are tested in AccessRulesTest
    @MockitoBean(name = "access")
    private AccessGuard access;

    private static final String NEW_ACCOUNT = """
            {"firstName":"Ranim","lastName":"Ben Ali","email":"ranim@example.com","password":"secret123"}""";

    @DynamicPropertySource
    static void issuer(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> ISSUER);
    }

    @AfterAll
    static void stopIssuer() {
        ISSUER_SERVER.stop(0);
    }

    @Test
    void noTokenReturnsJson401() throws Exception {
        mvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void studentCannotUseAdminRoutes() throws Exception {
        String token = token("STUDENT");

        mvc.perform(get("/api/users").header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
        mvc.perform(get("/api/users/email/a@b.tn").header("Authorization", token))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/users/" + UUID.randomUUID())
                        .header("Authorization", token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userService);
    }

    @Test
    void studentCanUseAuthenticatedRoutes() throws Exception {
        UUID id = UUID.randomUUID();
        when(access.isUser(id)).thenReturn(true);

        mvc.perform(get("/api/users/" + id)
                        .header("Authorization", token("STUDENT")))
                .andExpect(status().isOk());

        verify(userService).getUserById(id);
    }

    @Test
    void meRequiresLogin() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());

        verifyNoInteractions(currentUserService);
    }

    @Test
    void meUsesTheIdentityFromTheToken() throws Exception {
        String token = token("STUDENT");
        String subject = SignedJWT.parse(token.substring("Bearer ".length()))
                .getJWTClaimsSet().getSubject();

        mvc.perform(get("/api/users/me").header("Authorization", token))
                .andExpect(status().isOk());

        verify(currentUserService)
                .getOrCreate(argThat(jwt -> subject.equals(jwt.getSubject())));
    }

    @Test
    void disabledAccountReturnsJson403() throws Exception {
        when(currentUserService.getOrCreate(any()))
                .thenThrow(new AccountDisabledException("This account is disabled"));

        mvc.perform(get("/api/users/me").header("Authorization", token("STUDENT")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("This account is disabled"));
    }

    @Test
    void adminCanListUsers() throws Exception {
        mvc.perform(get("/api/users").header("Authorization", token("ADMIN")))
                .andExpect(status().isOk());

        verify(userService).getAllUsers();
    }

    @Test
    void wrongAudienceIsRejected() throws Exception {
        assertRejected(token(ISSUER, "another-service", 300, KEY, "ADMIN"));
    }

    @Test
    void wrongIssuerIsRejected() throws Exception {
        assertRejected(token("http://other/realms/Evolio", "UserService",
                300, KEY, "ADMIN"));
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        assertRejected(token(ISSUER, "UserService", -300, KEY, "ADMIN"));
    }

    @Test
    void wrongSignatureIsRejected() throws Exception {
        assertRejected(token(ISSUER, "UserService", 300, newKey(), "ADMIN"));
    }

    @Test
    void registerDoesNotRequireLogin() throws Exception {
        mvc.perform(post("/api/users/register")
                        .contentType("application/json").content(NEW_ACCOUNT))
                .andExpect(status().isCreated());

        verify(registrationService).register(argThat(dto ->
                dto.email().equals("ranim@example.com") && dto.firstName().equals("Ranim")));
    }

    @Test
    void registerValidatesTheFields() throws Exception {
        mvc.perform(post("/api/users/register").contentType("application/json")
                        .content("{\"firstName\":\"\",\"lastName\":\"A\",\"email\":\"bad\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.firstName").isNotEmpty())
                .andExpect(jsonPath("$.details.email").isNotEmpty())
                .andExpect(jsonPath("$.details.password").isNotEmpty());

        verifyNoInteractions(registrationService);
    }

    @Test
    void registerWithAUsedEmailReturns409() throws Exception {
        doThrow(new ConflictException("Email already used by another account"))
                .when(registrationService).register(any());

        mvc.perform(post("/api/users/register")
                        .contentType("application/json").content(NEW_ACCOUNT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already used by another account"));
    }

    @Test
    void forgotPasswordDoesNotRequireLogin() throws Exception {
        mvc.perform(post("/api/users/password/forgot")
                        .contentType("application/json").content("{\"email\":\"ranim@example.com\"}"))
                .andExpect(status().isAccepted());

        verify(passwordResetService).requestReset("ranim@example.com");
    }

    @Test
    void forgotPasswordValidatesTheEmail() throws Exception {
        mvc.perform(post("/api/users/password/forgot")
                        .contentType("application/json").content("{\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.email").isNotEmpty());

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void resetPasswordDoesNotRequireLogin() throws Exception {
        when(passwordResetService.isValid("abc")).thenReturn(true);

        mvc.perform(post("/api/users/password/check")
                        .contentType("application/json").content("{\"token\":\"abc\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
        mvc.perform(post("/api/users/password/reset")
                        .contentType("application/json").content("{\"token\":\"abc\",\"password\":\"NouveauMdp-2026\"}"))
                .andExpect(status().isNoContent());

        verify(passwordResetService).resetPassword("abc", "NouveauMdp-2026");
    }

    @Test
    void resetPasswordRejectsShortPasswords() throws Exception {
        mvc.perform(post("/api/users/password/reset")
                        .contentType("application/json").content("{\"token\":\"abc\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.password").isNotEmpty());

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void otherPostsStillNeedAdmin() throws Exception {
        mvc.perform(post("/api/users").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerDoesNotRequireLogin() throws Exception {
        // springdoc is not loaded in this test: 404 means security let it through.
        mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
    }

    private void assertRejected(String token) throws Exception {
        mvc.perform(get("/api/users").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        verifyNoInteractions(userService);
    }

    private static String token(String role) throws Exception {
        return token(ISSUER, "UserService", 300, KEY, role);
    }

    private static String token(String issuer, String audience,
                                long expiresInSeconds, RSAKey key, String role)
            throws Exception {

        Instant now = Instant.now();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
                new JWTClaimsSet.Builder()
                        .subject(UUID.randomUUID().toString())
                        .issuer(issuer)
                        .audience(audience)
                        .issueTime(Date.from(now.minusSeconds(600)))
                        .expirationTime(Date.from(now.plusSeconds(expiresInSeconds)))
                        .claim("realm_access", Map.of("roles", List.of(role)))
                        .build());
        jwt.sign(new RSASSASigner(key));
        return "Bearer " + jwt.serialize();
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String issuerUrl(HttpServer server) {
        return "http://localhost:" + server.getAddress().getPort() + "/realms/Evolio";
    }

    private static HttpServer startIssuer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(
                    InetAddress.getLoopbackAddress(), 0), 0);
            String url = issuerUrl(server);
            serve(server, "/realms/Evolio/.well-known/openid-configuration",
                    "{\"issuer\":\"" + url + "\",\"jwks_uri\":\"" + url + "/certs\"}");
            serve(server, "/realms/Evolio/certs",
                    new JWKSet(KEY.toPublicJWK()).toString());
            server.start();
            return server;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void serve(HttpServer server, String path, String json) {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        server.createContext(path, exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
    }
}
