
package com.evolio.apigateway;

import org.springframework.cloud.gateway.config.GlobalCorsProperties;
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

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())

                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/actuator/health").permitAll()
                        .pathMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        // Création de compte depuis le site (UserService)
                        .pathMatchers(org.springframework.http.HttpMethod.POST, "/users/api/users/register").permitAll()
                        .pathMatchers(org.springframework.http.HttpMethod.POST, "/users/api/users/password/*").permitAll()
                        // Photos de profil, affichées par des balises <img> (sans jeton)
                        .pathMatchers(org.springframework.http.HttpMethod.GET, "/users/api/users/*/photo").permitAll()
                        // Catalogue des cours : lecture publique ; créer, modifier et supprimer demandent un jeton
                        .pathMatchers(org.springframework.http.HttpMethod.GET, "/courses/api/courses/**", "/courses/api/categories/**").permitAll()
                        .pathMatchers(org.springframework.http.HttpMethod.GET, "/courses/swagger-ui/**", "/courses/v3/api-docs/**").permitAll()
                        // Enrollment : microservice sans Keycloak (learnerId manuel, pas d'authentification)
                        .pathMatchers("/enrollments/**").permitAll()
                        .pathMatchers("/quizzes/swagger-ui.html", "/quizzes/swagger-ui/**", "/quizzes/v3/api-docs/**").permitAll()
                        .anyExchange().authenticated()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(Customizer.withDefaults())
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
}
