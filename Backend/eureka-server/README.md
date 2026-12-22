# 🌐 Eureka Server - Service Registry

## 📖 Description

Eureka Server est le **Service Registry** pour la plateforme Evolio E-Learning. Il permet aux microservices de :
- ✅ S'enregistrer automatiquement au démarrage
- ✅ Se découvrir mutuellement sans configuration en dur
- ✅ Faire du load balancing automatique
- ✅ Détecter les services down

---

## 🚀 Démarrage

### Prérequis
- Java 17+
- Maven 3.9+

### Lancer Eureka Server

```bash
cd Backend/eureka-server
mvn spring-boot:run
```

**Ou avec le wrapper Maven** :
```bash
cd Backend/eureka-server
./mvnw spring-boot:run    # Linux/Mac
mvnw.cmd spring-boot:run  # Windows
```

---

## 🌐 Accès

- **Dashboard** : http://localhost:8761
- **Port** : 8761

---

## 📊 Dashboard Eureka

Une fois lancé, accède au dashboard pour voir :
- Liste des microservices enregistrés
- Statut de chaque service (UP/DOWN)
- Nombre d'instances par service
- Informations de santé

---

## 🔧 Configuration

### application.properties

```properties
spring.application.name=eureka-server
server.port=8761

# Ne pas s'enregistrer soi-même
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false

# Dashboard UI
eureka.dashboard.enabled=true
```

---

## 🔗 Enregistrer un microservice dans Eureka

### 1. Ajouter la dépendance Eureka Client dans le microservice

**pom.xml** :
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

### 2. Configurer l'application

**application.properties** :
```properties
spring.application.name=marketplace-service
server.port=8083

# Configuration Eureka Client
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
eureka.instance.prefer-ip-address=true
```

### 3. Annoter l'application (optionnel avec Spring Boot 3+)

```java
@SpringBootApplication
// @EnableDiscoveryClient  // Optionnel avec Spring Boot 3+
public class MarketplaceServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MarketplaceServiceApplication.class, args);
    }
}
```

### 4. Lancer le microservice

Le service s'enregistre automatiquement dans Eureka au démarrage !

---

## 📋 Ordre de Démarrage Recommandé

```
1. Eureka Server       (port 8761) ← TOUJOURS EN PREMIER
2. API Gateway         (port 8080)
3. user-service        (port 8081)
4. course-service      (port 8082)
5. marketplace-service (port 8083)
6. enrollment-service  (port 8084)
7. quiz-service        (port 8085)
8. community-service   (port 8086)
9. recommendation-service (port 8087)
```

---

## 🛠️ Technologies

- **Spring Boot** : 4.0.10
- **Spring Cloud** : 2025.1.4
- **Netflix Eureka Server**

---

## 📝 Notes

- Eureka Server doit être lancé **AVANT** tous les autres microservices
- Si un microservice démarre avant Eureka, il retente automatiquement la connexion
- Le dashboard permet de monitorer l'état de santé de tous les services
