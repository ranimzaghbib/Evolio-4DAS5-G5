package com.evolio.marketplaceservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI/Swagger pour la documentation de l'API
 */
@Configuration
public class OpenApiConfig {
    
    @Bean
    public OpenAPI marketplaceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Marketplace Service API")
                        .description("API pour la gestion du marketplace de ressources pédagogiques - Plateforme Evolio")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipe Evolio")
                                .email("contact@evolio.com")));
    }
}
