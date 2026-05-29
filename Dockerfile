# Etapa 1: Compilación del proyecto con Maven y Java 21
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

# Etapa 2: Entorno de ejecución ligero
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/pizzeria-*.jar app.jar

# Exponer el puerto dinámico configurado por Render
EXPOSE 8080

# Comando para arrancar Spring Boot
ENTRYPOINT ["java", "-jar", "app.jar"]