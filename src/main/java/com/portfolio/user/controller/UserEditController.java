package com.portfolio.user.controller;

import com.portfolio.user.dto.UpdateUserRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

/**
 * Controller for editing the currently authenticated user's details.
 * The endpoint expects a JWT in the Authorization header – the service extracts the user
 * from the token, applies the changes and returns the updated {@link UserResponse}.
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/user")
public class UserEditController {

    private static final Logger log = LoggerFactory.getLogger(UserEditController.class);

    @Autowired
    private UserService userService;

    /**
     * Update the authenticated user's profile (name, email, password).
     * The JWT token is taken from the Authorization header ("Bearer <token>").
     */
    @PutMapping("/profile")
    public ResponseEntity<UserResponse> editProfile(
            @Valid @RequestBody UpdateUserRequest request,
            @RequestHeader("Authorization") String authHeader) {
        log.info("Profile edit request: name={}, email={}", request.name(), request.email());
        UserResponse updated = userService.updateUserProfileFromAuthHeader(authHeader, request);
        return ResponseEntity.ok(updated);
    }
}
