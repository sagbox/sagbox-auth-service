package com.sagbox.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Public user profile — what the API returns.
 * Notice: NO passwordHash field. Never expose sensitive data in API responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private String id;
    private String email;
    private String name;
    private String role;
    private boolean verified;
    private LocalDateTime createdAt;
}
