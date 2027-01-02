
package com.evolio.apigateway;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.cloud.gateway.config.GlobalCorsProperties;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import reactor.core.publisher.Mono;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    static final String STUDENT = "STUDENT";
    static final String TEACHER = "TEACHER";
    static final String ADMIN = "ADMIN";

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())

                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/actuator/health").permitAll()
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Création de compte depuis le site (UserService)
                        .pathMatchers(HttpMethod.POST, "/users/api/users/register").permitAll()
                        .pathMatchers(HttpMethod.POST, "/users/api/users/password/*").permitAll()
                        // Photos de profil, affichées par des balises <img> (sans jeton)
                        .pathMatchers(HttpMethod.GET, "/users/api/users/*/photo").permitAll()
                        // Catalogue des cours : lecture publique ; créer, modifier et supprimer demandent un jeton
                        .pathMatchers(HttpMethod.GET, "/courses/api/courses/**", "/courses/api/categories/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/courses/swagger-ui/**", "/courses/v3/api-docs/**").permitAll()
                        // Enrollment — Swagger (futur) : public comme les autres services
                        .pathMatchers(HttpMethod.GET, "/enrollments/swagger-ui/**", "/enrollments/v3/api-docs/**").permitAll()
                        // Enrollment — Coupons : réservés à l'administrateur
                        .pathMatchers("/enrollments/api/coupons", "/enrollments/api/coupons/**").hasRole(ADMIN)
                        // Enrollment — Tout le reste : jeton valide requis (tout rôle)
                        .pathMatchers("/enrollments/**").authenticated()
                        .pathMatchers("/quizzes/swagger-ui.html", "/quizzes/swagger-ui/**", "/quizzes/v3/api-docs/**").permitAll()

                        // ---------- Permissions par rôle (rôles du realm Keycloak) ----------
                        // Sans jeton : 401. Avec un jeton sans le bon rôle : 403.

                        // Cours : créer, modifier, publier, archiver, supprimer → formateur ou admin
                        .pathMatchers(HttpMethod.POST, "/courses/api/courses", "/courses/api/courses/**").hasAnyRole(TEACHER, ADMIN)
                        .pathMatchers(HttpMethod.PUT, "/courses/api/courses/**").hasAnyRole(TEACHER, ADMIN)
                        .pathMatchers(HttpMethod.PATCH, "/courses/api/courses/**").hasAnyRole(TEACHER, ADMIN)
                        .pathMatchers(HttpMethod.DELETE, "/courses/api/courses/**").hasAnyRole(TEACHER, ADMIN)
                        // Catégories du catalogue : admin
                        .pathMatchers(HttpMethod.POST, "/courses/api/categories", "/courses/api/categories/**").hasRole(ADMIN)
                        .pathMatchers(HttpMethod.PUT, "/courses/api/categories/**").hasRole(ADMIN)
                        .pathMatchers(HttpMethod.DELETE, "/courses/api/categories/**").hasRole(ADMIN)

                        // Quiz : passer un quiz = tout utilisateur connecté (règle placée AVANT la suivante)
                        .pathMatchers(HttpMethod.POST, "/quizzes/api/quizzes/*/attempts").authenticated()
                        // Quiz : créer, modifier, ajouter des questions, supprimer → formateur ou admin
                        .pathMatchers(HttpMethod.POST, "/quizzes/api/quizzes", "/quizzes/api/quizzes/**").hasAnyRole(TEACHER, ADMIN)
                        .pathMatchers(HttpMethod.PUT, "/quizzes/api/quizzes/**").hasAnyRole(TEACHER, ADMIN)
                        .pathMatchers(HttpMethod.DELETE, "/quizzes/api/quizzes/**").hasAnyRole(TEACHER, ADMIN)

                        // Marketplace : valider ou refuser un produit (modération) → admin
                        .pathMatchers(HttpMethod.PATCH, "/marketplace/api/produits/*/valider", "/marketplace/api/produits/*/refuser").hasRole(ADMIN)

                        // Communauté : traiter les signalements → admin
                        .pathMatchers(HttpMethod.GET, "/community/api/community/reports", "/community/api/community/reports/**").hasRole(ADMIN)
                        .pathMatchers(HttpMethod.PUT, "/community/api/community/reports/**").hasRole(ADMIN)

                        .anyExchange().authenticated()
                )

                // Lit les rôles Keycloak (realm_access.roles) : ADMIN devient ROLE_ADMIN, etc.
                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles()))
                )

                .build();
    }

    // Applies the CORS rules from application.properties before security,
    // so that browsers can also read 401 responses.
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            GlobalCorsProperties corsProperties) {

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();
        source.setCorsConfigurations(corsProperties.getCorsConfigurations());
        return source;
    }

    /**
     * Rôles du realm Keycloak → autorités Spring : le jeton contient
     * "realm_access": { "roles": ["STUDENT", ...] } ; on en fait ROLE_STUDENT, etc.,
     * pour que hasRole("STUDENT") fonctionne (même règle que dans UserService).
     */
    static Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
