package com.evolio.quizservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI de quiz-service.
 * Page : http://localhost:8089/swagger-ui.html (direct)
 *     ou http://localhost:8090/quizzes/swagger-ui.html (via la Gateway).
 * Sécurité : jeton JWT Keycloak (bearer), vérifié par la Gateway.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer-jwt";

    @Bean
    public OpenAPI quizServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Evolio - Quiz Service API")
                        .description("Gestion des quiz d'un cours (questions, options) et correction des tentatives des étudiants. "
                                + "Appels synchrones vers course-service (OpenFeign) et événements RabbitMQ (quiz.created, quiz.deleted).")
                        .version("1.0.0")
                        .contact(new Contact().name("Maryem Saada - Equipe Evolio")))
                .components(new Components()
                        .addSecuritySchemes(BEARER, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton d'accès Keycloak (realm Evolio). Obligatoire via la Gateway.")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
