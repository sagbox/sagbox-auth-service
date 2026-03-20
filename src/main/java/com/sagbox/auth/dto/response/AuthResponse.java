package com.sagbox.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response for login and refresh endpoints.
 * Contains the JWT access token, refresh token, and basic user info.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;
    private String refreshToken;
    private String tokenType;       // Always "Bearer"
    private long expiresIn;         // Access token TTL in seconds
    private UserResponse user;
}
