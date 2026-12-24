package com.portfolio.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAdminRequest(
        @Size(max = 100, message = "Username must not exceed 100 characters")
        String username,

        @Size(max = 100, message = "Name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,

        String role,

        Boolean active
) {
    public String resolvedName() {
        if (username != null && !username.isBlank()) {
            return username.trim();
        }
        if (name != null && !name.isBlank()) {
            return name.trim();
        }
        return null;
    }
}
