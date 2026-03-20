package com.sagbox.auth.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT Authentication Filter.
 *
 * This runs BEFORE your controller code on every request.
 * It's part of the Spring Security "filter chain" — a series of filters
 * that process the request before it reaches your endpoint.
 *
 * Flow:
 * 1. Request arrives at /auth/me with header: Authorization: Bearer eyJhbG...
 * 2. This filter extracts "eyJhbG..." from the header
 * 3. JwtProvider verifies the signature and expiry
 * 4. If valid: sets the user in SecurityContext (now Spring Security knows who's calling)
 * 5. If invalid: does nothing (request continues as anonymous → Spring Security blocks it)
 * 6. Controller code can then access the authenticated user via SecurityContext
 *
 * OncePerRequestFilter guarantees this runs exactly once per request
 * (not multiple times if the request is forwarded internally).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && jwtProvider.isTokenValid(token)) {
            Claims claims = jwtProvider.parseToken(token);
            String userId = claims.getSubject();
            String role = claims.get("role", String.class);

            // Create an authentication object with the user's ID and role.
            // "ROLE_" prefix is required by Spring Security convention.
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId,    // principal — we store the user ID here
                            null,      // credentials — not needed after authentication
                            List.of(new SimpleGrantedAuthority("ROLE_" + role))
                    );

            // Set in SecurityContext — now this request is "authenticated".
            // Any @PreAuthorize check or SecurityContext access will see this user.
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        // Continue to the next filter (or the controller if this is the last filter).
        filterChain.doFilter(request, response);
    }

    /**
     * Extract JWT from the Authorization header.
     * Format: "Bearer eyJhbGciOi..." → returns "eyJhbGciOi..."
     */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
