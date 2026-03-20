plugins {
    java
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
}

group = "com.sagbox"
version = "0.1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

repositories {
    mavenCentral()
    mavenLocal() // To find sagbox-proto published locally
}

dependencies {
    // ── Our proto library (gRPC stubs + event classes) ──
    implementation("com.sagbox:sagbox-proto:0.1.0-SNAPSHOT")

    // ── Spring Boot Starters ──
    // "Starters" are curated dependency bundles. Each one pulls in everything
    // needed for a specific feature so you don't hunt for individual JARs.

    // Web starter: embedded Tomcat, Spring MVC, JSON serialization (Jackson)
    implementation("org.springframework.boot:spring-boot-starter-web")

    // JPA starter: Hibernate ORM, Spring Data JPA repositories, connection pooling (HikariCP)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // Security starter: Spring Security filter chain, authentication/authorization framework
    implementation("org.springframework.boot:spring-boot-starter-security")

    // Validation starter: Jakarta Bean Validation (@NotBlank, @Email, @Size, etc.)
    implementation("org.springframework.boot:spring-boot-starter-validation")

    // Redis starter: Spring Data Redis, connection factory, RedisTemplate
    implementation("org.springframework.boot:spring-boot-starter-data-redis")

    // AMQP starter: Spring AMQP, RabbitMQ connection factory, RabbitTemplate
    implementation("org.springframework.boot:spring-boot-starter-amqp")

    // Actuator: health checks (/actuator/health), metrics, info endpoints
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    // ── Database ──
    // PostgreSQL JDBC driver — lets Java talk to PostgreSQL
    runtimeOnly("org.postgresql:postgresql")

    // Flyway — database migration tool. Runs SQL scripts in order (V1__, V2__, etc.)
    // on startup to create/alter tables. Like "git for your database schema."
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")

    // ── JWT ──
    // JJWT library — creates and verifies JSON Web Tokens.
    // Three modules: api (interfaces), impl (logic), jackson (JSON parsing).
    implementation("io.jsonwebtoken:jjwt-api:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.6")

    // ── gRPC Server ──
    // grpc-spring-boot-starter: auto-configures a gRPC server inside this Spring Boot app.
    // Other services connect to this gRPC port (default 9090) to call ValidateToken, etc.
    implementation("net.devh:grpc-spring-boot-starter:3.1.0.RELEASE")

    // ── MapStruct ──
    // Generates Entity ↔ DTO mapping code at compile time.
    // You write an interface, MapStruct writes the implementation. Zero reflection overhead.
    implementation("org.mapstruct:mapstruct:1.5.5.Final")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.5.5.Final")

    // ── API Docs ──
    // SpringDoc: auto-generates Swagger UI at /swagger-ui.html from your controllers.
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")

    // ── Lombok (optional but reduces boilerplate) ──
    // Generates getters, setters, constructors, builders at compile time via annotations.
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    // Lombok + MapStruct need this binding to work together
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")

    // ── Testing ──
    testImplementation("org.springframework.boot:spring-boot-starter-test")  // JUnit 5, Mockito, AssertJ
    testImplementation("org.springframework.security:spring-security-test")  // Security test utilities
    testImplementation("org.testcontainers:junit-jupiter:1.20.3")            // Testcontainers JUnit integration
    testImplementation("org.testcontainers:postgresql:1.20.3")               // PostgreSQL testcontainer
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf(
        "-Amapstruct.defaultComponentModel=spring" // MapStruct uses Spring DI
    ))
}

tasks.withType<Test> {
    useJUnitPlatform()
}
