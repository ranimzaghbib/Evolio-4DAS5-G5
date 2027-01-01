package com.evolio.apigateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.cloud.gateway.config.GlobalCorsProperties;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.JwtMutator;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Règles de la Gateway : 401 sans jeton, 403 sans le bon rôle, accès avec le bon rôle. */
@WebFluxTest(controllers = RoleRulesTest.AnyRoute.class)
@Import({SecurityConfig.class, RoleRulesTest.AnyRoute.class})
class RoleRulesTest {

    /** Remplace les services derrière la Gateway : toute route répond 200 si la sécurité la laisse passer. */
    @RestController
    static class AnyRoute {
        @RequestMapping("/**")
        String ok() {
            return "ok";
        }
    }

    @Autowired
    WebTestClient client;

    @MockitoBean
    ReactiveJwtDecoder jwtDecoder;

    @MockitoBean
    GlobalCorsProperties corsProperties;

    private static JwtMutator as(String... roles) {
        return mockJwt()
                .jwt(j -> j.claim("realm_access", Map.of("roles", List.of(roles))))
                .authorities(SecurityConfig::realmRoles);
    }

    @Test
    void noTokenGives401() {
        client.post().uri("/courses/api/courses").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void studentCannotCreateACourseButTeacherCan() {
        client.mutateWith(as("STUDENT")).post().uri("/courses/api/courses").exchange().expectStatus().isForbidden();
        client.mutateWith(as("TEACHER")).post().uri("/courses/api/courses").exchange().expectStatus().isOk();
        client.mutateWith(as("ADMIN")).delete().uri("/courses/api/courses/42").exchange().expectStatus().isOk();
    }

    @Test
    void catalogueStaysPublic() {
        client.get().uri("/courses/api/courses").exchange().expectStatus().isOk();
    }

    @Test
    void studentCanTakeAQuizButNotCreateOne() {
        client.mutateWith(as("STUDENT")).post().uri("/quizzes/api/quizzes/7/attempts").exchange().expectStatus().isOk();
        client.mutateWith(as("STUDENT")).post().uri("/quizzes/api/quizzes").exchange().expectStatus().isForbidden();
        client.mutateWith(as("TEACHER")).post().uri("/quizzes/api/quizzes/7/questions").exchange().expectStatus().isOk();
    }

    @Test
    void adminOnlyRoutes() {
        client.mutateWith(as("TEACHER")).post().uri("/courses/api/categories").exchange().expectStatus().isForbidden();
        client.mutateWith(as("STUDENT")).patch().uri("/marketplace/api/produits/3/valider").exchange().expectStatus().isForbidden();
        client.mutateWith(as("ADMIN")).patch().uri("/marketplace/api/produits/3/valider").exchange().expectStatus().isOk();
        client.mutateWith(as("STUDENT")).get().uri("/community/api/community/reports").exchange().expectStatus().isForbidden();
    }

    @Test
    void otherRoutesOnlyNeedALogin() {
        client.mutateWith(as("STUDENT")).get().uri("/users/api/users/me").exchange().expectStatus().isOk();
        client.get().uri("/users/api/users/me").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void readsRealmRolesFromTheToken() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("TEACHER", "default-roles-evolio"))).build();

        assertThat(SecurityConfig.realmRoles(jwt)).extracting(Object::toString)
                .containsExactly("ROLE_TEACHER", "ROLE_default-roles-evolio");
        assertThat(SecurityConfig.realmRoles(Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build()))
                .isEmpty();
    }
}
