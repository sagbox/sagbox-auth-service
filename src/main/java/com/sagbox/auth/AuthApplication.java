package com.sagbox.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Auth Service.
 *
 * @SpringBootApplication is a convenience annotation that combines:
 *   @Configuration     — this class can define @Bean methods
 *   @EnableAutoConfiguration — Spring Boot auto-configures based on your dependencies
 *   @ComponentScan     — scans com.sagbox.auth.* for @Service, @Controller, @Repository, etc.
 *
 * SpringApplication.run() starts the embedded Tomcat server (REST on 8001)
 * and the gRPC server (on 9001), connects to PostgreSQL, Redis, RabbitMQ.
 */
@SpringBootApplication
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
