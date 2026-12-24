package com.portfolio.user.dto;

import com.portfolio.user.entity.User;
import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String name,
        String email,
        String provider,
        String role,
        LocalDateTime createdDate
) {
    public UserResponse(Long id, String name, String email, LocalDateTime createdDate) {
        this(id, name, email, "LOCAL", "USER", createdDate);
    }

    public UserResponse(Long id, String name, String email, String provider, LocalDateTime createdDate) {
        this(id, name, email, provider, "USER", createdDate);
    }

    public static UserResponse fromEntity(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getProvider() != null ? user.getProvider().name() : "LOCAL",
                user.getRole() != null ? user.getRole().name() : "USER",
                user.getCreatedDate()
        );
    }
}
