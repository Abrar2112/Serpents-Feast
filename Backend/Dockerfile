# Stage 1: Build Spring Boot JAR menggunakan Gradle & JDK 17
FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /app

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew

COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test

# Stage 2: Runtime image ringan dengan batas RAM aman untuk Free Tier (512 MB)
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

COPY --from=builder /app/build/libs/serpents-feast-backend-1.0.0.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
