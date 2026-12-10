package com.portfolio.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * DTO for updating user profile. All fields are optional; only provided fields will be updated.
 */
public record UpdateUserRequest(
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @Email(message = "Email format is invalid")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        // Current password is required only when changing password.
        String currentPassword,

        // Password is optional for profile update; validated only when provided.
        String password
) {
}
