package com.sagbox.auth.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for POST /auth/register.
 *
 * Jakarta Validation annotations (@NotBlank, @Email, @Size) are checked
 * automatically by Spring when you add @Valid to the controller parameter.
 * If validation fails, Spring returns 400 Bad Request with error details.
 */
@Data  // Lombok: generates getters, setters, toString, equals, hashCode
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 128, message = "Password must be 8-128 characters")
    private String password;

    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;
}
