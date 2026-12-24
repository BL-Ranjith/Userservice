package com.portfolio.user.service;

import com.portfolio.user.dto.CreateAdminRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.dto.UpdateUserRequest;
import com.portfolio.user.entity.AuthProvider;
import com.portfolio.user.entity.Role;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.DuplicateResourceException;
import com.portfolio.user.exception.InvalidCredentialsException;
import com.portfolio.user.exception.ResourceNotFoundException;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.repository.UserRepositoryCustom;
import com.portfolio.user.security.JwtService;
import com.portfolio.user.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final UserRepositoryCustom userRepositoryCustom;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
            UserRepositoryCustom userRepositoryCustom,
            JwtService jwtService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userRepositoryCustom = userRepositoryCustom;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<UserResponse> getAllUsers(String name, String email) {
        List<User> users = userRepositoryCustom.findAll(name, email);
        return users.stream()
                .map(UserResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public UserResponse getUserById(Long id, Authentication authentication) {
        authorizeUserAccess(id, authentication);
        User user = userRepositoryCustom.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        log.debug("Fetched user details for id={}", id);
        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse updateUserProfileFromAuthHeader(String authHeader, UpdateUserRequest request) {
        String email;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            email = jwtService.extractEmail(authHeader.substring(7));
        } else if (authHeader != null && authHeader.contains("@")) {
            email = authHeader.trim().toLowerCase();
        } else {
            email = jwtService.extractEmail(authHeader);
        }
        log.info("Updating profile for user {} via JWT token", email);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name().trim());
        }
        if (user.getProvider() == AuthProvider.LOCAL) {
            if (request.email() != null && !request.email().isBlank()) {
                user.setEmail(request.email().trim().toLowerCase());
            }
            if (request.password() != null && !request.password().isBlank()) {
                if (request.currentPassword() == null || request.currentPassword().isBlank()
                        || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                    throw new InvalidCredentialsException("Current password is incorrect");
                }
                user.setPassword(passwordEncoder.encode(request.password()));
            }
        }
        User saved = userRepository.save(user);
        log.info("User profile updated: id={}, email={}", saved.getId(), saved.getEmail());
        return UserResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile(String authHeader) {
        String email;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            email = jwtService.extractEmail(authHeader.substring(7));
        } else if (authHeader != null && authHeader.contains("@")) {
            email = authHeader.trim().toLowerCase();
        } else {
            email = jwtService.extractEmail(authHeader);
        }
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for email: " + email));
        log.debug("Fetched current profile for user id={}", user.getId());
        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse updateUserRole(Long id, Role role) {
        User user = userRepositoryCustom.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setRole(role);
        User saved = userRepositoryCustom.save(user);
        log.info("Updated role for user id={} to role={}", saved.getId(), saved.getRole());
        return UserResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public UserResponse createUserBySuperAdmin(CreateAdminRequest request) {
        String normalizedName = request.resolvedName();
        if (normalizedName == null || normalizedName.isBlank()) {
            throw new IllegalArgumentException("Username or name is required");
        }
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered: " + normalizedEmail);
        }
        if (userRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Username is already taken: " + normalizedName);
        }

        Role targetRole = Role.SUPER_ADMIN;
        if (request.role() != null && !request.role().isBlank()) {
            try {
                targetRole = Role.valueOf(request.role().trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid role: " + request.role());
            }
        }

        User user = new User();
        user.setName(normalizedName);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setProvider(AuthProvider.LOCAL);
        user.setRole(targetRole);

        User saved = userRepositoryCustom.save(user);
        if (saved == null) {
            throw new IllegalStateException("Failed to save user");
        }
        log.info("SUPER_ADMIN created user id={}, email={}, role={}", saved.getId(), saved.getEmail(), saved.getRole());
        return UserResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUserByAdmin(Long id, String name, String email, Role role) {
        User user = userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        if (name != null && !name.isBlank()) {
            user.setName(name.trim());
        }
        if (email != null && !email.isBlank()) {
            String normalizedEmail = email.trim().toLowerCase();
            if (!normalizedEmail.equalsIgnoreCase(user.getEmail())
                    && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                throw new DuplicateResourceException("Email already in use: " + normalizedEmail);
            }
            user.setEmail(normalizedEmail);
        }
        if (role != null) {
            user.setRole(role);
        }
        User saved = userRepository.save(user);
        log.info("SUPER_ADMIN updated user id={}, email={}, role={}", saved.getId(), saved.getEmail(), saved.getRole());
        return UserResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void softDeleteUser(Long id) {
        User user = userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setDeleted(true);
        userRepository.save(user);
        log.info("SUPER_ADMIN soft-deleted user id={}, email={}", user.getId(), user.getEmail());
    }

    private void authorizeUserAccess(Long requestedId, Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication context is missing");
        }
        boolean isInternalOrSuperAdmin = authentication.getAuthorities().stream()
                .anyMatch(auth -> "ROLE_INTERNAL".equals(auth.getAuthority())
                        || "ROLE_SUPER_ADMIN".equals(auth.getAuthority()));
        if (isInternalOrSuperAdmin) {
            return;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserPrincipal userPrincipal && requestedId.equals(userPrincipal.getId())) {
            return;
        }
        throw new AccessDeniedException("You are not authorized to access user id: " + requestedId);
    }
}
