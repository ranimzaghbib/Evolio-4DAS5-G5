package com.evolio.marketplaceservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

/**
 * Configuration de la sécurité pour le Marketplace Service
 * Utilise Keycloak comme serveur d'authentification OAuth2/JWT
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    /**
     * Configure la chaîne de filtres de sécurité
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Désactive CSRF (stateless API avec JWT)
            .csrf(csrf -> csrf.disable())
            
            // Configure les autorisations
            .authorizeHttpRequests(auth -> auth
                // Endpoints publics (Swagger, Actuator, Health)
                .requestMatchers(
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/actuator/health",
                    "/actuator/info"
                ).permitAll()
                
                // Endpoints publics pour consultation du marketplace (produits publiés uniquement)
                .requestMatchers(
                    "/api/produits/catalogue",
                    "/api/produits/type/**",
                    "/api/produits/recherche",
                    "/api/avis/produit/**",
                    "/api/avis/note-moyenne/**"
                ).permitAll()
                
                // Note: GET /api/produits/{id} et GET /api/avis/{id} nécessitent authentication
                // mais la logique métier autorise la consultation publique des produits PUBLIE
                
                // Tous les autres endpoints nécessitent une authentification
                .anyRequest().authenticated()
            )
            
            // Configure OAuth2 Resource Server avec JWT
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
                )
            )
            
            // Stateless (pas de session HTTP)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );

        return http.build();
    }

    /**
     * Convertisseur JWT pour extraire les rôles depuis les claims Keycloak
     * Les rôles Keycloak sont dans realm_access.roles par défaut
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        
        // Converter custom pour extraire les rôles de realm_access.roles
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            
            // Récupérer le claim realm_access
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            
            if (realmAccess != null) {
                Object rolesObject = realmAccess.get("roles");
                
                if (rolesObject instanceof Collection<?> roles) {
                    roles.stream()
                            .filter(String.class::isInstance)
                            .map(String.class::cast)
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                            .forEach(authorities::add);
                }
            }
            
            return authorities;
        });
        
        return converter;
    }
}
