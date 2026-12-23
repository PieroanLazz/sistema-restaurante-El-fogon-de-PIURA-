# syntax=docker/dockerfile:1

# ---- Etapa 1: compilación con Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# Descargar dependencias primero para aprovechar la caché de capas
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- Etapa 2: ejecución con JRE ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd --system fogon && useradd --system --gid fogon --home-dir /app fogon

COPY --from=build --chown=fogon:fogon /workspace/target/el-fogon-web-3.1.jar app.jar

USER fogon
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
