# Étape 1 : compiler le .jar (même modèle que course-service)
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
COPY quiz-service/pom.xml quiz-service/
COPY quiz-service/src quiz-service/src
RUN mvn -q -f quiz-service/pom.xml package -DskipTests

# Étape 2 : lancer le .jar dans une petite image Java
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/quiz-service/target/quiz-service-*.jar app.jar
EXPOSE 8089
# Variables utiles dans Docker : DB_URL, DB_USERNAME, DB_PASSWORD,
# EUREKA_URL, EUREKA_PREFER_IP, RABBITMQ_HOST
ENTRYPOINT ["java", "-jar", "app.jar"]
