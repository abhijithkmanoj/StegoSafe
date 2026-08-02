# ---- Stage 1: Build ----
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /workspace/app

# Copy Maven wrapper and config first so dependency download is cached
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Ensure the wrapper is executable even if the exec bit was lost on commit
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy sources and build the executable fat JAR
COPY src src
RUN ./mvnw package -DskipTests

# ---- Stage 2: Runtime ----
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Run as a non-root user for security
RUN useradd --create-home --shell /bin/bash spring
USER spring

COPY --from=build /workspace/app/target/*.jar app.jar

# Render injects a dynamic $PORT; the app reads it via server.port=${PORT:8080}
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
