package com.evolio.messagerieservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI messagerieOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Messagerie Service API")
                        .description("API de messagerie privée pour la plateforme Evolio — conversations directes et de groupe")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipe Evolio")
                                .email("contact@evolio.com")));
    }
}
