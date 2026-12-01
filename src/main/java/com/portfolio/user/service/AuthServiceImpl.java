package com.portfolio.user.service;

import com.portfolio.user.dto.AuthResponse;
import com.portfolio.user.dto.LoginRequest;
import com.portfolio.user.dto.RegisterRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.DuplicateResourceException;
import com.portfolio.user.exception.InvalidCredentialsException;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.repository.UserRepositoryCustom;
import com.portfolio.user.security.JwtService;
import com.portfolio.user.security.LoginAttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final UserRepositoryCustom userRepositoryCustom;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public AuthServiceImpl(
            UserRepository userRepository,
            UserRepositoryCustom userRepositoryCustom,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            LoginAttemptService loginAttemptService) {
        this.userRepository = userRepository;
        this.userRepositoryCustom = userRepositoryCustom;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String normalizedName = request.name().trim();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered: " + normalizedEmail);
        }
        if (userRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Username is already taken: " + normalizedName);
        }

        User user = new User();
        user.setName(normalizedName);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));

        User saved = userRepository.save(user);
        log.info("Registered new user id={} email={}", saved.getId(), saved.getEmail());
        return UserResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Check if account is locked
        if (loginAttemptService.isBlocked(normalizedEmail)) {
            log.warn("Locked account login attempt for email={}", normalizedEmail);
            throw new InvalidCredentialsException("Account locked after multiple failed attempts");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));
            // Successful login -> reset attempts
            loginAttemptService.loginSucceeded(normalizedEmail);
        } catch (AuthenticationException ex) {
            log.warn("Failed login attempt for email={}", normalizedEmail);
            // Record failure; if locked, propagate lock message
            boolean locked = loginAttemptService.loginFailed(normalizedEmail);
            if (locked) {
                throw new InvalidCredentialsException("Account locked after 5 failed attempts");
            }
            throw new InvalidCredentialsException("Invalid email or password");
        }

        User user = userRepositoryCustom.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        String token = jwtService.generateToken(user);
        log.info("Authenticated user id={} email={}", user.getId(), user.getEmail());
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.fromEntity(user));
    }
}