# Multi-stage Dockerfile for deploying Glow Beauty Store Spring Boot Backend on Render
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache Maven dependencies first
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copy source and build production JAR
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN mkdir -p /app/uploads/products
COPY --from=builder /app/target/glow-beauty-backend-1.0.0.jar app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
