package com.sagbox.auth.config;

import com.sagbox.auth.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security configuration.
 *
 * Key concepts:
 * - SecurityFilterChain: defines the order of security filters and access rules
 * - STATELESS session: no HTTP session (we use JWT, not cookies)
 * - CSRF disabled: not needed for stateless JWT-based APIs
 * - CORS: allows frontend (different origin) to call this API
 *
 * @EnableMethodSecurity enables @PreAuthorize annotations on controllers
 * (e.g., @PreAuthorize("hasRole('ADMIN')"))
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // Enables @PreAuthorize on controller methods
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                // Disable CSRF — not needed for stateless REST APIs.
                // CSRF protection is for cookie-based sessions (which we don't use).
                .csrf(AbstractHttpConfigurer::disable)

                // CORS — allow frontend to make cross-origin requests
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Stateless session — no HTTP session, every request is authenticated via JWT
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // URL-level access rules
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints — no JWT required
                        .requestMatchers(
                                "/auth/register",
                                "/auth/login",
                                "/auth/refresh",
                                "/auth/forgot-password",
                                "/auth/reset-password"
                        ).permitAll()
                        // Actuator health check — public (used by K8s probes)
                        .requestMatchers("/actuator/health/**").permitAll()
                        // Swagger UI — public
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )

                // Add our JWT filter BEFORE Spring's default username/password filter.
                // This ensures JWT is checked first on every request.
                .addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class)

                // Security headers (equivalent to Helmet.js in Node)
                .headers(headers -> headers
                        .contentTypeOptions(contentType -> {})      // X-Content-Type-Options: nosniff
                        .frameOptions(frame -> frame.deny())         // X-Frame-Options: DENY
                        .xssProtection(xss -> {})                    // X-XSS-Protection
                )

                .build();
    }

    /**
     * BCrypt password encoder with strength 12.
     * BCrypt automatically handles salting (each hash includes a random salt).
     * Strength 12 means 2^12 = 4096 iterations — good balance of security vs speed.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * AuthenticationManager — used by login endpoint to verify credentials.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * CORS configuration.
     * Allows the React frontend (localhost:5173 in dev) to make API calls.
     * In production, this would be the Cloudflare Pages domain.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "https://*.sagbox.dev"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
