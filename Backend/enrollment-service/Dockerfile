# ============================================================
# Dockerfile — enrollment-service
# Build multi-stage : Maven (build) + JRE Eclipse Temurin 17 (run)
# ============================================================

# ── Stage 1 : build ─────────────────────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app

# Copier uniquement les fichiers Maven en premier pour profiter
# du cache de couches : les dépendances ne sont retéléchargées
# que si pom.xml change.
COPY .mvn/ .mvn/
COPY mvnw mvnw.cmd pom.xml ./
RUN chmod +x mvnw

# Télécharger les dépendances sans compiler les sources
RUN ./mvnw dependency:go-offline -q --no-transfer-progress

# Copier le code source
COPY src/ src/

# Construire le JAR exécutable (tests ignorés : ils nécessitent PostgreSQL)
RUN ./mvnw package -DskipTests -q --no-transfer-progress

# ── Stage 2 : run ────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Copier uniquement le JAR produit par le stage builder
COPY --from=builder /app/target/enrollment-service-*.jar enrollment-service.jar

# Port exposé par enrollment-service
EXPOSE 8084

# Démarrage avec encodage UTF-8 obligatoire (spring.mandatory-file-encoding)
ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-jar", "enrollment-service.jar"]
