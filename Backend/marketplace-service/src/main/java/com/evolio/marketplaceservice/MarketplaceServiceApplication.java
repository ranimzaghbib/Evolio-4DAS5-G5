package com.evolio.marketplaceservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Application principale du microservice Marketplace
 * Gère la vente et l'achat de ressources pédagogiques numériques
 */
@SpringBootApplication
@EnableDiscoveryClient  // Active l'enregistrement dans Eureka
public class MarketplaceServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MarketplaceServiceApplication.class, args);
    }
}
