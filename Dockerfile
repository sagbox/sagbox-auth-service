# Stage 1: Build
# Uses the full JDK (includes compiler) to build the application.
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts ./
# Download dependencies first (cached if build files don't change)
RUN ./gradlew dependencies --no-daemon || true
COPY src/ src/
RUN ./gradlew bootJar --no-daemon

# Stage 2: Runtime
# Uses the slim JRE (no compiler) — much smaller image (~200MB vs ~500MB).
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar

# Non-root user for security
RUN addgroup -S sagbox && adduser -S sagbox -G sagbox
USER sagbox

EXPOSE 8001 9001
ENTRYPOINT ["java", "-jar", "app.jar"]
