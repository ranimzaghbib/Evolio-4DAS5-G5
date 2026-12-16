package com.evolio.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.metrics.MetricsProperties;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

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

}
