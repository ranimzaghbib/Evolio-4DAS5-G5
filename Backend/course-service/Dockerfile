# Step 1: build the .jar file
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
COPY course-service/pom.xml course-service/
COPY course-service/src course-service/src
RUN mvn -q -f course-service/pom.xml package -DskipTests

# Step 2: run it
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/course-service/target/course-service-*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]