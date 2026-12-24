package com.portfolio.user.controller;

import com.portfolio.user.dto.CreateAdminRequest;
import com.portfolio.user.dto.UpdateRoleRequest;
import com.portfolio.user.dto.UserResponse;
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
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Admin", description = "Super Admin only management endpoints")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/verify")
    @Operation(summary = "Verify SUPER_ADMIN access")
    public ResponseEntity<Map<String, Object>> verifySuperAdmin(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "authorized", true,
                "email", authentication.getName(),
                "role", "SUPER_ADMIN"
        ));
    }

    @GetMapping("/users")
    @Operation(summary = "List all users (SUPER_ADMIN only)")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email) {
        log.debug("SUPER_ADMIN fetching all users name={}, email={}", name, email);
        return ResponseEntity.ok(userService.getAllUsers(name, email));
    }

    @PostMapping("/users")
    @Operation(summary = "Create a new user/admin account (SUPER_ADMIN only)")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateAdminRequest request) {
        log.info("SUPER_ADMIN creating user email={}", request.email());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUserBySuperAdmin(request));
    }

    @PutMapping("/users/{id}/role")
    @Operation(summary = "Update a user's role (SUPER_ADMIN only)")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleRequest request) {
        log.info("SUPER_ADMIN updating role for user id={} to {}", id, request.role());
        return ResponseEntity.ok(userService.updateUserRole(id, request.role()));
    }
}
