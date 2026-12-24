package com.portfolio.user.controller;

import com.portfolio.user.dto.CreateAdminRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.Role;
import com.portfolio.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Authenticated user profile and lookup endpoints")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "List all users (SUPER_ADMIN only)")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email) {
        log.debug("SUPER_ADMIN listing users name={} email={}", name, email);
        return ResponseEntity.ok(userService.getAllUsers(name, email));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create a new user/admin account (SUPER_ADMIN only)")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateAdminRequest request) {
        log.debug("SUPER_ADMIN creating user email={}", request.email());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUserBySuperAdmin(request));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get current authenticated user's profile")
    public ResponseEntity<UserResponse> getProfile(Authentication authentication) {
        log.debug("Fetching profile for principal={}", authentication.getName());
        return ResponseEntity.ok(userService.getCurrentUserProfile(authentication.getName()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user details by ID")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id,
            Authentication authentication) {
        log.debug("Fetching user id={}", id);
        return ResponseEntity.ok(userService.getUserById(id, authentication));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Update user details by ID (SUPER_ADMIN only)")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String name = body.get("name");
        String email = body.get("email");
        String roleStr = body.get("role");
        Role role = (roleStr != null && !roleStr.isBlank()) ? Role.valueOf(roleStr.trim().toUpperCase()) : null;
        log.debug("SUPER_ADMIN updating user id={} name={} email={} role={}", id, name, email, role);
        return ResponseEntity.ok(userService.updateUserByAdmin(id, name, email, role));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Soft-delete user by ID (SUPER_ADMIN only)")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long id) {
        log.debug("SUPER_ADMIN soft-deleting user id={}", id);
        userService.softDeleteUser(id);
        return ResponseEntity.ok(Map.of("message", "User soft-deleted successfully"));
    }
}
