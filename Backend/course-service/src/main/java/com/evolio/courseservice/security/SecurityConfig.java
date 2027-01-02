package com.evolio.courseservice.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {

        // 401 : pas de jeton, ou jeton invalide
        AuthenticationEntryPoint unauthorized = (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            errors.resolveException(request, response, null,
                    new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connectez-vous pour continuer"));
        };
        // 403 : connecté, mais sans le bon rôle
        AccessDeniedHandler forbidden = (request, response, ex) ->
                errors.resolveException(request, response, null,
                        new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous n'avez pas le droit de faire cette action"));

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Lecture ouverte : CourseAccess cache les brouillons et les cours archivés
                        .requestMatchers(HttpMethod.GET).permitAll()
                        // Catégories : ADMIN seulement (même règle que la Gateway)
                        .requestMatchers("/api/categories/**").hasRole("ADMIN")
                        // Cours : créer, modifier, publier, archiver, supprimer
                        .anyRequest().hasAnyRole("TEACHER", "ADMIN"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .oauth2ResourceServer(oauth -> oauth
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    // Keycloak met les rôles dans realm_access.roles ; Spring attend ROLE_TEACHER, ROLE_ADMIN...
    private JwtAuthenticationConverter keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::readRoles);
        return converter;
    }

    private static Collection<GrantedAuthority> readRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return AuthorityUtils.createAuthorityList(roles.stream().map(role -> "ROLE_" + role).toList());
    }
}
