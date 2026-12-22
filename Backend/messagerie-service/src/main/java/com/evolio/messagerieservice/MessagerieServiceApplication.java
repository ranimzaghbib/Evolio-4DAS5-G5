package com.evolio.messagerieservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class MessagerieServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MessagerieServiceApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("💬 Messagerie Service démarré !");
        System.out.println("🌐 URL : http://localhost:8088");
        System.out.println("📋 Swagger : http://localhost:8088/swagger-ui.html");
        System.out.println("========================================\n");
    }
}
