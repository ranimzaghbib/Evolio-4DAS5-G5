
package tn.esprit.userservice;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandler errorHandler)
            throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> auth

                        // Documentation Swagger
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Création de compte depuis le site : publique
                        .requestMatchers(
                                HttpMethod.POST, "/api/users/register"
                        ).permitAll()

                        // Mot de passe oublié : public (forgot, check, reset)
                        .requestMatchers(
                                HttpMethod.POST, "/api/users/password/*"
                        ).permitAll()

                        // Photo de profil : visible sans connexion (balises <img>)
                        .requestMatchers(
                                HttpMethod.GET, "/api/users/*/photo"
                        ).permitAll()

                        // Consulter tous les utilisateurs : ADMIN uniquement
                        .requestMatchers(
                                HttpMethod.GET, "/api/users"
                        ).hasRole("ADMIN")

                        // Recherche par email : ADMIN uniquement
                        .requestMatchers(
                                HttpMethod.GET, "/api/users/email/**"
                        ).hasRole("ADMIN")

                        // Retirer sa photo : le propriétaire (vérifié par @access)
                        .requestMatchers(
                                HttpMethod.DELETE, "/api/users/*/photo"
                        ).authenticated()

                        // Suppression : ADMIN uniquement
                        .requestMatchers(
                                HttpMethod.DELETE, "/api/users/**"
                        ).hasRole("ADMIN")

                        // Création administrative : ADMIN uniquement
                        .requestMatchers(
                                HttpMethod.POST, "/api/users"
                        ).hasRole("ADMIN")

                        // Les autres opérations nécessitent une authentification
                        .requestMatchers("/api/users/**").authenticated()

                        .anyRequest().authenticated()
                )

                // Réponses 401 et 403 en JSON
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Collection<GrantedAuthority> authorities =
                    new ArrayList<>();

            Map<String, Object> realmAccess =
                    jwt.getClaim("realm_access");

            if (realmAccess != null) {

                Object rolesObject = realmAccess.get("roles");

                if (rolesObject instanceof Collection<?> roles) {

                    roles.stream()
                            .filter(String.class::isInstance)
                            .map(String.class::cast)
                            .map(role -> new SimpleGrantedAuthority(
                                    "ROLE_" + role
                            ))
                            .forEach(authorities::add);
                }
            }

            return authorities;
        });

        return converter;
    }
}
