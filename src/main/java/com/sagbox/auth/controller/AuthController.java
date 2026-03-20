package com.sagbox.auth.controller;

import com.sagbox.auth.dto.request.LoginRequest;
import com.sagbox.auth.dto.request.RefreshTokenRequest;
import com.sagbox.auth.dto.request.RegisterRequest;
import com.sagbox.auth.dto.request.UpdateProfileRequest;
import com.sagbox.auth.dto.response.AuthResponse;
import com.sagbox.auth.dto.response.UserResponse;
import com.sagbox.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for authentication endpoints.
 *
 * @RestController = @Controller + @ResponseBody
 *   → All methods return JSON (not HTML views)
 *
 * @RequestMapping("/auth") = all endpoints in this controller start with /auth
 *
 * @Valid on request body params triggers Jakarta Bean Validation.
 *   If validation fails, Spring automatically returns 400 with error details.
 *
 * Authentication parameter: Spring Security injects the authenticated user.
 *   authentication.getName() returns the user ID (set by JwtAuthenticationFilter).
 *
 * ResponseEntity<T> lets you control the HTTP status code and headers.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentication and user management")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request.getRefreshToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and revoke refresh token")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserResponse> getProfile(Authentication authentication) {
        // authentication.getName() returns the user ID (set in JwtAuthenticationFilter)
        UserResponse response = authService.getProfile(authentication.getName());
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        UserResponse response = authService.updateProfile(authentication.getName(), request);
        return ResponseEntity.ok(response);
    }
}
