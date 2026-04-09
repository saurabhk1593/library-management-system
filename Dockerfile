# --- Build stage ---
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

# Copy Maven wrapper and pom first for layer caching
COPY pom.xml .
COPY src ./src

# Package, skipping tests (tests run separately)
RUN apk add --no-cache maven && mvn package -DskipTests

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user for security
RUN addgroup -S library && adduser -S library -G library
USER library

COPY --from=builder /app/target/library-management-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]