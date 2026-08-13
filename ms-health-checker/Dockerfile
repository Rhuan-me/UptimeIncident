# Stage 1: Build da aplicação Java
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copia e baixa dependências primeiro (aproveita cache do Docker)
COPY pom.xml .
RUN mvn dependency:go-offline

# Copia os fontes e gera o JAR
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Imagem final enxuta de execução
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]