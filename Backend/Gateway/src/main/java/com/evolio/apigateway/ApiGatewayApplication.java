package com.evolio.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.metrics.MetricsProperties;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

/**
 * Gateway - Point d'entrée unique pour la plateforme Evolio
 * 
 * Rôles :
 * - Routage des requêtes vers les microservices appropriés
 * - Découverte automatique des services via Eureka
 * - Load balancing automatique
 * - Gestion centralisée du CORS
 * 
 * URL : http://localhost:8090
 * 
 * Routes configurées :
 * - /users/** → USER-SERVICE (port 8081)
 * - /courses/** → COURSE-SERVICE (port 8082)
 * - /marketplace/** → MARKETPLACE-SERVICE (port 8083)
 * - /enrollments/** → ENROLLMENT-SERVICE (port 8084)
 * - /quizzes/** → QUIZ-SERVICE (port 8085)
 * - /community/** → COMMUNITY-SERVICE (port 8086)
 * - /recommendations/** → RECOMMENDATION-SERVICE (port 8087)
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("🚪 Gateway démarré avec succès !");
        System.out.println("🌐 URL : http://localhost:8090");
        System.out.println("📊 Actuator : http://localhost:8090/actuator");
        System.out.println("========================================\n");
    }

    /**
     * Routes déclarées en Java (en plus de celles de application.properties).
     * Quiz : le frontend appelle http://localhost:8090/api/quizzes/... et la Gateway
     * transmet à quiz-service, trouvé dans Eureka (lb = load balancing).
     */
    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("Quiz", r -> r.path("/api/quizzes/**", "/api/attempts/**")
                        // quiz-service ajoute aussi ses en-têtes CORS : on n'en garde qu'un
                        .filters(f -> f.dedupeResponseHeader(
                                "Access-Control-Allow-Origin Access-Control-Allow-Credentials", "RETAIN_FIRST"))
                        .uri("lb://quiz-service"))
                .build();
    }

}
