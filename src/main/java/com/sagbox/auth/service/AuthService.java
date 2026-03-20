package com.sagbox.auth.service;

import com.sagbox.auth.dto.request.LoginRequest;
import com.sagbox.auth.dto.request.RegisterRequest;
import com.sagbox.auth.dto.request.UpdateProfileRequest;
import com.sagbox.auth.dto.response.AuthResponse;
import com.sagbox.auth.dto.response.UserResponse;
import com.sagbox.auth.entity.RefreshToken;
import com.sagbox.auth.entity.User;
import com.sagbox.auth.mapper.UserMapper;
import com.sagbox.auth.repository.RefreshTokenRepository;
import com.sagbox.auth.repository.UserRepository;
import com.sagbox.auth.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Core business logic for authentication.
 *
 * @Service — Spring manages this as a singleton bean.
 * @Transactional — methods run inside a database transaction.
 *   If any step fails, all DB changes in that method are rolled back.
 * @RequiredArgsConstructor — Lombok generates a constructor that injects all 'final' fields.
 *   This is the preferred way to do dependency injection in Spring (constructor injection).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final UserMapper userMapper;
    private final EventPublisher eventPublisher;

    @Value("${jwt.refresh-token.expiration}")
    private long refreshTokenExpiration;

    /**
     * Register a new user.
     *
     * Flow:
     * 1. Check if email already exists → 409 Conflict if yes
     * 2. Hash the password with BCrypt
     * 3. Save user to DB
     * 4. Generate JWT access token + refresh token
     * 5. Publish "user.registered" event to RabbitMQ (Job Scheduler sends welcome email)
     * 6. Return tokens + user info
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check for duplicate email
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        // Create and save user
        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .build();
        user = userRepository.save(user);

        // Generate tokens
        String accessToken = jwtProvider.generateAccessToken(user);
        RefreshToken refreshToken = createRefreshToken(user);

        // Publish event (async — doesn't block the response)
        try {
            eventPublisher.publishUserRegistered(user);
        } catch (Exception e) {
            // Don't fail registration if RabbitMQ is down
            log.warn("Failed to publish user.registered event: {}", e.getMessage());
        }

        log.info("User registered: id={}, email={}", user.getId(), user.getEmail());

        return buildAuthResponse(accessToken, refreshToken.getToken(), user);
    }

    /**
     * Login with email and password.
     *
     * Flow:
     * 1. Find user by email → 401 if not found
     * 2. Verify password against BCrypt hash → 401 if wrong
     * 3. Generate new token pair
     * 4. Return tokens + user info
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        String accessToken = jwtProvider.generateAccessToken(user);
        RefreshToken refreshToken = createRefreshToken(user);

        log.info("User logged in: id={}", user.getId());

        return buildAuthResponse(accessToken, refreshToken.getToken(), user);
    }

    /**
     * Refresh tokens — exchange a valid refresh token for a new token pair.
     *
     * Flow:
     * 1. Look up refresh token in DB → 401 if not found
     * 2. Check if valid (not revoked, not expired) → 401 if invalid
     * 3. Revoke the old refresh token (single-use — prevents replay attacks)
     * 4. Issue new access token + new refresh token
     *
     * This is called "token rotation" — every refresh invalidates the old token.
     * If an attacker steals a refresh token and uses it AFTER the legitimate user,
     * the stolen token is already revoked.
     */
    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken existingToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (!existingToken.isValid()) {
            throw new IllegalArgumentException("Refresh token expired or revoked");
        }

        // Revoke old token
        existingToken.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(existingToken);

        // Issue new pair
        User user = existingToken.getUser();
        String newAccessToken = jwtProvider.generateAccessToken(user);
        RefreshToken newRefreshToken = createRefreshToken(user);

        return buildAuthResponse(newAccessToken, newRefreshToken.getToken(), user);
    }

    /**
     * Logout — revoke the refresh token.
     * The access token will expire naturally (15 min).
     */
    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue)
                .ifPresent(token -> {
                    token.setRevokedAt(LocalDateTime.now());
                    refreshTokenRepository.save(token);
                });
    }

    /**
     * Get current user profile.
     */
    @Transactional(readOnly = true)
    public UserResponse getProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return userMapper.toResponse(user);
    }

    /**
     * Update current user profile.
     */
    @Transactional
    public UserResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (request.getName() != null) {
            user.setName(request.getName());
        }

        user = userRepository.save(user);
        return userMapper.toResponse(user);
    }

    // --- Private helpers ---

    /**
     * Create and persist a new refresh token for the user.
     * The token is an opaque UUID — not a JWT. It's looked up in DB to verify.
     */
    private RefreshToken createRefreshToken(User user) {
        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000))
                .build();
        return refreshTokenRepository.save(refreshToken);
    }

    private AuthResponse buildAuthResponse(String accessToken, String refreshToken, User user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtProvider.getAccessTokenExpiration() / 1000) // Convert ms to seconds
                .user(userMapper.toResponse(user))
                .build();
    }
}
