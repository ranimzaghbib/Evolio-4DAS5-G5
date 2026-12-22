package com.evolio.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Eureka Server - Service Registry pour la plateforme Evolio
 * 
 * Ce serveur permet aux microservices de :
 * - S'enregistrer automatiquement au démarrage
 * - Se découvrir mutuellement sans configuration en dur
 * - Faire du load balancing automatique
 * 
 * Dashboard accessible sur : http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("🚀 Eureka Server démarré avec succès !");
        System.out.println("📊 Dashboard : http://localhost:8761");
        System.out.println("========================================\n");
    }

}
