# Etapa 1: Compilacion con Maven y Java 21
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Copiar definicion de dependencias y codigo fuente
COPY pom.xml .
COPY src ./src

# Compilar la aplicacion ignorando los tests para acelerar el deploy
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
VOLUME /tmp

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]