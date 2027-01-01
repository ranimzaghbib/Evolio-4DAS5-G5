package com.evolio.courseservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    // Titre de la page, et bouton "Authorize" pour coller le jeton Keycloak
    @Bean
    public OpenAPI courseOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Course Service API")
                        .description("Cours, modules, ressources et catégories de la plateforme Evolio")
                        .version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes("jeton", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"));
    }

    // Ajoute les codes d'erreur à chaque opération
    @Bean
    public OpenApiCustomizer errorResponses() {
        return api -> {
            // Format de nos erreurs (Problem Details)
            api.getComponents().addSchemas("Erreur", new ObjectSchema()
                    .addProperty("title", new StringSchema().example("Bad Request"))
                    .addProperty("status", new IntegerSchema().example(400))
                    .addProperty("detail", new StringSchema().example("Champs invalides : price"))
                    .addProperty("errors", new MapSchema().additionalProperties(new StringSchema())));

            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                boolean write = method != PathItem.HttpMethod.GET;
                boolean update = method == PathItem.HttpMethod.PUT || method == PathItem.HttpMethod.PATCH;
                if (operation.getRequestBody() != null || path.endsWith("/publish")) {
                    add(operation, "400", "Données invalides");
                }
                if (write) {
                    add(operation, "401", "Jeton absent ou invalide");
                    add(operation, "403", "Pas le droit de faire cette action");
                }
                if (path.contains("{id}")) {
                    add(operation, "404", "Introuvable");
                }
                if (update || (write && path.startsWith("/api/categories"))) {
                    add(operation, "409", "Conflit : statut du cours, nom déjà pris ou catégorie utilisée");
                }
            }));
        };
    }

    private void add(Operation operation, String code, String description) {
        operation.getResponses().addApiResponse(code, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/Erreur")))));
    }
}